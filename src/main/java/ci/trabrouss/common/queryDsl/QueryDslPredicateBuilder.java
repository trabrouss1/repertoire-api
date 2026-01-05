package ci.trabrouss.repertoire.common.queryDsl;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.dsl.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Component
public class QueryDslPredicateBuilder<T> {

    // Ensemble des champs communs fréquemment utilisés, définis pour un traitement
    // spécial
    private static final Set<String> COMMON_FIELDS = new HashSet<>(Arrays.asList("id", "code", "libelle", "name"));

    // La méthode principale qui construit un prédicat basé sur les champs non nuls
    // de l'objet de recherche (searchRequest)
    public BooleanBuilder buildPredicate(T searchRequest, PathBuilder<?> entityPath) {
        log.debug("Batiment predicate for search dto: {}", searchRequest.getClass().getSimpleName());
        BooleanBuilder predicate = new BooleanBuilder(); // Initialisation d'un BooleanBuilder pour contenir le prédicat
                                                         // final
        List<Field> fields = getAllFields(searchRequest.getClass()); // Récupère tous les champs de la classe
                                                                     // searchRequest
        Class<?> typeClasse = entityPath.getType();
        List<Field> entityAttributs = List.of(typeClasse.getDeclaredFields());

        for (Field field : fields) {
            field.setAccessible(true); // Rendre le champ accessible pour la réflexion
            try {
                Object fieldValue = field.get(searchRequest); // Récupère la valeur du champ dans l'objet searchRequest
                String fieldName = field.getName();
                if (fieldValue != null) {
                    log.debug("Processing field: {} with value: {}", fieldName, fieldValue);

                    if (isCommonField(fieldName)) {
                        handleCommonField(entityPath, predicate, fieldName, fieldValue);
                        // Traite les champs associés, comme les clés étrangères ou les relations
                    } else if (isAssociatedEntityField(fieldName)) {
                        if (entityAttributs.stream()
                                .anyMatch(f -> f.getName().equals(getAssociatedEntityName(fieldName))))
                            handleAssociatedEntityField(entityPath, predicate, fieldName, fieldValue);
                        // Traite les champs simples comme les String, Long, Integer, etc.
                    } else {
                        boolean isEntityField = entityAttributs.stream().anyMatch(f -> f.getName().equals(fieldName));
                        if (isEntityField)
                            handleSimpleField(entityPath, predicate, field, fieldValue);
                        else
                            handleDateField(entityPath, predicate, field, fieldValue);
                    }
                }
            } catch (IllegalAccessException e) {
                log.error("Error accessing field value for field: {}", field.getName(), e);
            }
        }

        return predicate; // Retourne le prédicat final construit
    }

    // Vérifie si un champ est un champ commun
    private boolean isCommonField(String fieldName) {
        return COMMON_FIELDS.contains(fieldName.toLowerCase());
    }

    // Gère les champs communs
    private void handleCommonField(PathBuilder<?> entityPath, BooleanBuilder predicate, String fieldName,
            Object fieldValue) {
        if (fieldValue instanceof String) {
            StringPath stringPath = entityPath.getString(fieldName);
            predicate.or(createStringPredicate(stringPath, (String) fieldValue));
        } else if (fieldValue instanceof Enum<?>) {
            @SuppressWarnings("unchecked")
            Class<? extends Enum> enumClass = (Class<? extends Enum>) fieldValue.getClass();
            EnumPath enumPath = entityPath.getEnum(fieldName, enumClass);
            predicate.or(enumPath.eq(fieldValue));
        } else {
            Field field = getField(entityPath.getType(), fieldName);
            handleSimpleField(entityPath, predicate, field, fieldValue);
        }
    }

    // Vérifie si un champ est un champ d'entité associée (clé étrangère, code,
    // libellé, etc.)
    private boolean isAssociatedEntityField(String fieldName) {
        return fieldName.endsWith("Id") || fieldName.endsWith("Code") || fieldName.endsWith("Libelle")
                || fieldName.endsWith("Name");
    }

    // Vérifie si un champ est un champ d'entité associée (clé étrangère, code,
    // libellé, etc.)
    private String getAssociatedEntityName(String fieldName) {
        if (fieldName.endsWith("Id"))
            return fieldName.substring(0, fieldName.length() - 2);
        else if (fieldName.endsWith("Code"))
            return fieldName.substring(0, fieldName.length() - 4);
        else if (fieldName.endsWith("Libelle"))
            return fieldName.substring(0, fieldName.length() - 6);
        else if (fieldName.endsWith("Name"))
            return fieldName.substring(0, fieldName.length() - 4);
        else
            return "";
    }

    // Gère les champs associés (relations avec d'autres entités)
    private void handleAssociatedEntityField(PathBuilder<?> entityPath, BooleanBuilder predicate, String fieldName,
            Object fieldValue) {
        if (fieldName.endsWith("Id")) {
            handleForeignKeyField(entityPath, predicate, fieldName, fieldValue);
        } else if (fieldName.endsWith("Code") || fieldName.endsWith("Libelle") || fieldName.endsWith("Name")) {
            String suffix = fieldName.substring(fieldName.length() - 4);
            String associatedEntityName = fieldName.substring(0, fieldName.indexOf(suffix));
            String attributeName = suffix.toLowerCase();
            StringPath associatedEntityPath = entityPath.get(associatedEntityName).getString(attributeName);
            predicate.or(createStringPredicate(associatedEntityPath, (String) fieldValue));
        } else if (fieldName.contains("_")) {
            handleNestedField(entityPath, predicate, fieldName, fieldValue);
        }
    }

    // Gère les champs imbriqués (noms de champs utilisant des délimiteurs comme
    // "_")
    private void handleNestedField(PathBuilder<?> entityPath, BooleanBuilder predicate, String fieldName,
            Object fieldValue) {
        String[] parts = fieldName.split("_");
        PathBuilder<?> path = entityPath;
        for (int i = 0; i < parts.length - 1; i++) {
            path = path.get(parts[i]);
        }
        String lastField = parts[parts.length - 1];

        if (isCommonField(lastField)) {
            handleCommonField(path, predicate, lastField, fieldValue);
        } else if (fieldValue instanceof String) {
            StringPath stringPath = path.getString(lastField);
            predicate.or(createStringPredicate(stringPath, (String) fieldValue));
        } else if (fieldValue instanceof Long) {
            NumberPath<Long> numberPath = path.getNumber(lastField, Long.class);
            predicate.or(numberPath.eq((Long) fieldValue));
        } else if (fieldValue instanceof Integer) {
            NumberPath<Integer> numberPath = path.getNumber(lastField, Integer.class);
            predicate.or(numberPath.eq((Integer) fieldValue));
        } else if (fieldValue instanceof Double) {
            NumberPath<Double> numberPath = path.getNumber(lastField, Double.class);
            predicate.or(numberPath.eq((Double) fieldValue));
        } else if (fieldValue instanceof Enum<?>) {
            Class<? extends Enum> enumClass = (Class<? extends Enum>) fieldValue.getClass();
            EnumPath enumPath = path.getEnum(lastField, enumClass);
            predicate.or(enumPath.eq(fieldValue));
        }
    }

    // Gère les champs de clés étrangères (ex. "fonctionnaliteId")
    private void handleForeignKeyField(PathBuilder<?> entityPath, BooleanBuilder predicate, String fieldName,
            Object fieldValue) {
        String associatedEntityName = fieldName.substring(0, fieldName.length() - 2);
        if (fieldValue instanceof Long) {
            NumberPath<Long> numberPath = entityPath.get(associatedEntityName).getNumber("id", Long.class);
            predicate.or(numberPath.eq((Long) fieldValue));
        } else if (fieldValue instanceof Integer) {
            NumberPath<Integer> numberPath = entityPath.get(associatedEntityName).getNumber("id", Integer.class);
            predicate.or(numberPath.eq((Integer) fieldValue));
        } else if (fieldValue instanceof Double) {
            NumberPath<Double> numberPath = entityPath.get(associatedEntityName).getNumber("id", Double.class);
            predicate.or(numberPath.eq((Double) fieldValue));
        } else if (fieldValue instanceof String) {
            StringPath stringPath = entityPath.get(associatedEntityName).getString("id");
            predicate.or(stringPath.eq((String) fieldValue));
        }
    }

    // Gère les champs simples (non associés) tels que String, Long, Integer,
    // Double, etc.
    private void handleSimpleField(PathBuilder<?> entityPath, BooleanBuilder predicate, Field field,
            Object fieldValue) {
        if (field == null)
            return;

        String fieldName = field.getName();
        Class<?> fieldType = field.getType();

        if (fieldType.isEnum()) {
            @SuppressWarnings("unchecked")
            Class<? extends Enum> enumClass = (Class<? extends Enum>) fieldType;
            EnumPath enumPath = entityPath.getEnum(fieldName, enumClass);
            predicate.or(enumPath.eq(fieldValue));
        } else if (String.class.equals(fieldType)) {
            StringPath stringPath = entityPath.getString(fieldName);
            predicate.or(createStringPredicate(stringPath, (String) fieldValue));
        } else if (Long.class.equals(fieldType)) {
            NumberPath<Long> numberPath = entityPath.getNumber(fieldName, Long.class);
            predicate.or(numberPath.eq((Long) fieldValue));
        } else if (Integer.class.equals(fieldType)) {
            NumberPath<Integer> numberPath = entityPath.getNumber(fieldName, Integer.class);
            predicate.or(numberPath.eq((Integer) fieldValue));
        } else if (Double.class.equals(fieldType)) {
            NumberPath<Double> numberPath = entityPath.getNumber(fieldName, Double.class);
            predicate.or(numberPath.eq((Double) fieldValue));
        } else if (Boolean.class.equals(fieldType)) {
            BooleanPath booleanPath = entityPath.getBoolean(fieldName);
            predicate.or(booleanPath.eq((Boolean) fieldValue));
        }
    }

    private void handleDateField(PathBuilder<?> entityPath, BooleanBuilder predicate, Field field, Object fieldValue) {
        if (field == null)
            return;

        String fieldName = field.getName();
        Class<?> fieldType = field.getType();

        if (LocalDateTime.class.equals(fieldType)) {
            handleDateTimeField(entityPath, predicate, fieldName, (LocalDateTime) fieldValue, (T) fieldValue);
        } else if (LocalDate.class.equals(fieldType)) {
            handleDateField(entityPath, predicate, fieldName, (LocalDate) fieldValue, (T) fieldValue);
        }
    }

    // Gère les champs de type LocalDateTime avec possibilité de plages de dates
    private void handleDateTimeField(PathBuilder<?> entityPath, BooleanBuilder predicate, String fieldName,
            LocalDateTime fieldValue, T searchRequest) {
        String baseFieldName = fieldName.replace("From", "").replace("To", "");
        DateTimePath<LocalDateTime> dateTimePath = entityPath.getDateTime(baseFieldName, LocalDateTime.class);
        log.debug("Handling DateTime field: {}", baseFieldName);

        try {
            Field fromField = getField(searchRequest.getClass(), baseFieldName + "From");
            Field toField = getField(searchRequest.getClass(), baseFieldName + "To");

            if (fromField != null && toField != null) {
                fromField.setAccessible(true);
                toField.setAccessible(true);

                LocalDateTime dateFrom = (LocalDateTime) fromField.get(searchRequest);
                LocalDateTime dateTo = (LocalDateTime) toField.get(searchRequest);

                log.debug("DateTime range: from {} to {}", dateFrom, dateTo);

                if (Objects.nonNull(dateFrom) && Objects.nonNull(dateTo)) {
                    predicate.and(dateTimePath.between(dateFrom, dateTo));
                } else if (Objects.nonNull(dateFrom)) {
                    predicate.and(dateTimePath.goe(dateFrom));
                } else if (Objects.nonNull(dateTo)) {
                    predicate.and(dateTimePath.loe(dateTo));
                } else if (Objects.nonNull(fieldValue)) {
                    predicate.and(dateTimePath.eq(fieldValue));
                }
            } else {
                log.warn("DateTime fields {}From or {}To not found", baseFieldName, baseFieldName);
            }
        } catch (IllegalAccessException e) {
            log.error("Error handling DateTime field: {}", baseFieldName, e);
        }
    }

    // Gère les champs de type LocalDate avec possibilité de plages de dates
    private void handleDateField(PathBuilder<?> entityPath, BooleanBuilder predicate, String fieldName,
            LocalDate fieldValue, T searchRequest) {
        String baseFieldName = fieldName.replace("From", "").replace("To", "");
        DatePath<LocalDate> datePath = entityPath.getDate(baseFieldName, LocalDate.class);
        log.debug("Handling Date field: {}", baseFieldName);

        try {
            Field fromField = getField(searchRequest.getClass(), baseFieldName + "From");
            Field toField = getField(searchRequest.getClass(), baseFieldName + "To");

            if (fromField != null && toField != null) {
                fromField.setAccessible(true);
                toField.setAccessible(true);

                LocalDate dateFrom = (LocalDate) fromField.get(searchRequest);
                LocalDate dateTo = (LocalDate) toField.get(searchRequest);

                log.debug("Date range: from {} to {}", dateFrom, dateTo);

                if (Objects.nonNull(dateFrom) && Objects.nonNull(dateTo)) {
                    predicate.and(datePath.between(dateFrom, dateTo));
                } else if (Objects.nonNull(dateFrom)) {
                    predicate.and(datePath.goe(dateFrom));
                } else if (Objects.nonNull(dateTo)) {
                    predicate.and(datePath.loe(dateTo));
                } else if (Objects.nonNull(fieldValue)) {
                    predicate.and(datePath.eq(fieldValue));
                }
            } else {
                log.warn("Date fields {}From or {}To not found", baseFieldName, baseFieldName);
            }
        } catch (IllegalAccessException e) {
            log.error("Error handling Date field: {}", baseFieldName, e);
        }
    }

    // Utilise la réflexion pour obtenir un champ par nom, même s'il se trouve dans
    // une superclasse
    private Field getField(Class<?> clazz, String fieldName) {
        while (clazz != null && clazz != Object.class) {
            try {
                return clazz.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            }
        }
        return null;
    }

    // Récupère tous les champs de la classe, y compris ceux des superclasses
    private List<Field> getAllFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        while (type != null && type != Object.class) {
            fields.addAll(Arrays.asList(type.getDeclaredFields()));
            type = type.getSuperclass();
        }
        return fields;
    }

    // Crée un prédicat pour un champ String avec plusieurs options (égalité,
    // contains, startsWith, endsWith)
    private BooleanBuilder createStringPredicate(StringPath field, String value) {
        log.debug("Creating predicate for String field: {} with value: {}", field, value);
        BooleanBuilder predicate = new BooleanBuilder();
        predicate.or(field.eq(value));
        predicate.or(field.containsIgnoreCase(value));
        predicate.or(field.startsWith(value));
        predicate.or(field.endsWith(value));
        return predicate;
    }
}