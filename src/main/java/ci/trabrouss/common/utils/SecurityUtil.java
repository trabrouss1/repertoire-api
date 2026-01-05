//package ci.trabrouss.repertoire.common.utils;
//
//import org.springframework.security.core.Authentication;
//import org.springframework.security.core.GrantedAuthority;
//import org.springframework.security.core.context.SecurityContextHolder;
//
///**
// * Classe utilitaire pour les opérations liées à la sécurité et aux rôles
// */
//public class SecurityUtil {
//
//    /**
//     * Vérifie si l'utilisateur connecté a le rôle ADMIN
//     *
//     * @return true si l'utilisateur a le rôle ADMIN, false sinon
//     */
//    public static boolean isAdmin() {
//        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
//        if (authentication == null || !authentication.isAuthenticated()) {
//            return false;
//        }
//        return authentication.getAuthorities().stream()
//                .map(GrantedAuthority::getAuthority)
//                .anyMatch(role -> role.equals("ADMIN") || role.equals("ROLE_ADMIN"));
//    }
//
//    /**
//     * Vérifie si l'utilisateur connecté a un rôle spécifique
//     *
//     * @param roleName le nom du rôle à vérifier (avec ou sans préfixe ROLE_)
//     * @return true si l'utilisateur a le rôle, false sinon
//     */
//    public static boolean hasRole(String roleName) {
//        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
//        if (authentication == null || !authentication.isAuthenticated()) {
//            return false;
//        }
//        String roleWithPrefix = roleName.startsWith("ROLE_") ? roleName : "ROLE_" + roleName;
//        return authentication.getAuthorities().stream()
//                .map(GrantedAuthority::getAuthority)
//                .anyMatch(role -> role.equals(roleName) || role.equals(roleWithPrefix));
//    }
//
//    /**
//     * Récupère le nom d'utilisateur de l'utilisateur connecté
//     *
//     * @return le nom d'utilisateur ou null si non authentifié
//     */
//    public static String getCurrentUsername() {
//        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
//        if (authentication == null || !authentication.isAuthenticated()) {
//            return null;
//        }
//        return authentication.getName();
//    }
//}
