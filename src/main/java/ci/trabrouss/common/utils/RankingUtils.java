package ci.trabrouss.repertoire.common.utils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class RankingUtils {

    public static Map<Long, Integer> fonctionDeClassement(Map<Long, Double> moyennes) {
        if (moyennes == null || moyennes.isEmpty()) {
            return new HashMap<>();
        }

        List<Map.Entry<Long, Double>> entries = moyennes.entrySet().stream()
                .filter(entry -> entry.getKey() != null)
                .sorted((e1, e2) -> {
                    int cmp = Double.compare(e2.getValue(), e1.getValue());
                    return cmp != 0 ? cmp : Long.compare(e1.getKey(), e2.getKey());
                })
                .collect(Collectors.toList());

        Map<Long, Integer> classement = new HashMap<>();
        int currentRank = 1;
        Double previousValue = null;

        for (int i = 0; i < entries.size(); i++) {
            Map.Entry<Long, Double> entry = entries.get(i);
            double currentValue = entry.getValue();

            if (previousValue == null || Double.compare(currentValue, previousValue) != 0) {
                currentRank = i + 1;
            }

            classement.put(entry.getKey(), currentRank);
            previousValue = currentValue;
        }

        return classement;
    }
}

