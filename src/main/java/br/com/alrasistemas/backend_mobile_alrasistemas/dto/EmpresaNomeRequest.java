package br.com.alrasistemas.backend_mobile_alrasistemas.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record EmpresaNomeRequest(
        @NotEmpty
        @Size(max = 200)
        List<@Valid @NotBlank @Size(max = 100) String> idsSistema
) {
}
