package wms.orion.migrations.recebimento;

public record ReceivingLineDTO(
        String sku,
        int quantidadeEsperada,
        String lote
) {}
