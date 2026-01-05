package ci.trabrouss.domain.contact.dto;

import ci.trabrouss.common.deserializer.LocalDateTimeDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

import java.util.Date;

public record ContactRequestDTO(

    @Schema(
        description = "Le nom",
        example = "KONATE",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Le nom est obligatoire")
    String nom,

    @Schema(
        description = "Le prènom(s)",
        example = "Adama",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    String prenom,

    @Schema(
        description = "Le email",
        example = "adama@gmail.com",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    String email,

    @Schema(
        description = "Le numéro de le téléphone",
        example = "070707070707",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    String numero,

    @Schema(
        description = "L'image du contact",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    String image,
    @Schema(
        description = "L'entreprise du contact",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    String entreprise,

    @JsonDeserialize(using = LocalDateTimeDeserializer.class)
    Date date_annniversaire
) {}
