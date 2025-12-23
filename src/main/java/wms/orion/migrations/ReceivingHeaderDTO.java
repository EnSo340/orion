package wms.orion.migrations;

import wms.orion.migrations.recebimento.ReceivingLineDTO;

import java.time.LocalDateTime;
import java.util.List;

public record ReceivingHeaderDTO(
        String numeroNotaFiscal,
        LocalDateTime dataChegada,
        String fornecedorCnpj,
        List<ReceivingLineDTO> lines) {
}
