package ci.trabrouss.domain.contact.dto;

import ci.trabrouss.common.contract.response.ResponseBase;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ContactResponseDTO extends ResponseBase {
    private String nom;
    private String prenom;
    private String email;
    private String numero;
    private String image;
    private String entreprise;
    private Date date_annniversaire;
}
