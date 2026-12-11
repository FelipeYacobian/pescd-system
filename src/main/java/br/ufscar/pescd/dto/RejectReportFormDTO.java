package br.ufscar.pescd.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RejectReportFormDTO {

    @NotBlank(message = "O parecer é obrigatório para reprovar o relatório.")
    private String parecer;
}
