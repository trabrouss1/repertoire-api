package ci.trabrouss.repertoire.domain.contact;

import ci.trabrouss.repertoire.common.entities.BaseEntity;
import jakarta.persistence.Entity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.util.Date;

@Getter
@Setter
@Entity
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@SQLDelete(sql = "UPDATE contact SET deleted_at = NOW() WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
public class Contact extends BaseEntity {
    private String nom;
    private String prenom;
    private String email;
    private String numero;
    private String image;
    private String entreprise;
    private Date date_annniversaire;
}
