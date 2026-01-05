package ci.trabrouss.repertoire.common.contract.response;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ResponseType {
    SUCCESS(HttpStatus.OK, "Opération réussie"),
    CREATED(HttpStatus.CREATED, "Ressource créée avec succès"),
    UPDATED(HttpStatus.OK, "Ressource mise à jour avec succès"),
    DELETED(HttpStatus.NO_CONTENT, "Ressource supprimée avec succès");

    private final HttpStatus status;
    private final String message;

    ResponseType(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }
}
