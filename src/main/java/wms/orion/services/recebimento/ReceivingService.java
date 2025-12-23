package wms.orion.services.recebimento;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import wms.orion.models.inbound.enums.StatusRecebimento;
import wms.orion.models.inbound.recebimento.ReceivingHeader;
import wms.orion.models.inbound.recebimento.ReceivingLine;
import wms.orion.models.inventory.WarehouseInventory;
import wms.orion.models.repositories.InventoryRepository;
import wms.orion.models.repositories.ReceivingHeaderRepository;
import wms.orion.models.repositories.ReceivingLineRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ReceivingService {

    private final ReceivingHeaderRepository headerRepository;
    private final ReceivingLineRepository lineRepository;
    private final InventoryRepository inventoryRepository;

    public ReceivingService(ReceivingHeaderRepository headerRepository,
                            ReceivingLineRepository lineRepository,
                            InventoryRepository inventoryRepository) {
        this.headerRepository = headerRepository;
        this.lineRepository = lineRepository;
        this.inventoryRepository = inventoryRepository;
    }

    public Optional<ReceivingHeader> buscarPorNumeroNota(String numeroNF) {
        return headerRepository.findByNumeroNotaFiscal(numeroNF);
    }

    public List<ReceivingLine> consultarTotalConferido(String numeroNF) {
        return buscarHeaderPorNF(numeroNF).getReceivingLines();
    }

    private String generateLicensePlate() {
        return "LP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    @Transactional
    public ReceivingHeader processarNovaNotaFiscal(ReceivingHeader header, List<ReceivingLine> lines) {
        if (headerRepository.findByNumeroNotaFiscal(header.getNumeroNotaFiscal()).isPresent()) {
            throw new IllegalArgumentException("NF " + header.getNumeroNotaFiscal() + " já registrada.");
        }
        header.setStatus(StatusRecebimento.AGUARDANDO_RECEBIMENTO);
        ReceivingHeader savedHeader = headerRepository.save(header);
        for (ReceivingLine line : lines) {
            line.setHeader(savedHeader);
            line.setStatus(StatusRecebimento.AGUARDANDO_RECEBIMENTO);
            lineRepository.save(line);
        }
        return savedHeader;
    }

    @Transactional
    public void registrarConferencia(String numeroNF, String sku, int quantidade, String lote) {
        if (quantidade <= 0) throw new IllegalArgumentException("Quantidade deve ser maior que zero.");

        ReceivingHeader header = headerRepository.findByNumeroNotaFiscal(numeroNF)
                .orElseThrow(() -> new RuntimeException("NF não encontrada."));

        ReceivingLine line = header.getReceivingLines().stream()
                .filter(l -> l.getSku().equals(sku))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("SKU não pertence a esta NF."));

        int totalAposLeitura = line.getQuantidadeRecebida() + quantidade;
        if (totalAposLeitura > line.getQuantidadeEsperada()) {
            throw new RuntimeException("Excesso! Falta receber: " + (line.getQuantidadeEsperada() - line.getQuantidadeRecebida()));
        }

        line.setQuantidadeRecebida(totalAposLeitura);
        line.setLote(lote);
        if (header.getStatus() == StatusRecebimento.AGUARDANDO_RECEBIMENTO) header.setStatus(StatusRecebimento.EM_CONFERENCIA);

        lineRepository.save(line);
        verificarEFinalizarAutomaticamente(header);
    }

    private void verificarEFinalizarAutomaticamente(ReceivingHeader header) {
        boolean concluido = header.getReceivingLines().stream()
                .allMatch(l -> l.getQuantidadeRecebida() == l.getQuantidadeEsperada());
        if (concluido) concluirRecebimento(header.getNumeroNotaFiscal());
    }

    @Transactional
    public void concluirRecebimento(String numeroNotaFiscal) {
        ReceivingHeader header = headerRepository.findByNumeroNotaFiscal(numeroNotaFiscal)
                .orElseThrow(() -> new IllegalArgumentException("NF não encontrada."));

        if (header.getStatus() == StatusRecebimento.RECEBIMENTO_CONCLUIDO) return;

        for (ReceivingLine line : header.getReceivingLines()) {
            if (line.getQuantidadeRecebida() > 0) {
                WarehouseInventory inventory = new WarehouseInventory();
                inventory.setLicensePlate(generateLicensePlate());
                inventory.setSku(line.getSku());
                inventory.setLote(line.getLote());
                inventory.setQuantity(line.getQuantidadeRecebida());
                inventory.setReceivingHeaderId(header.getId());
                inventory.setLocationCode("DOCK-01");
                inventory.setStatus(StatusRecebimento.ESTOQUE_AREA_RECEBIMENTO);

                inventoryRepository.save(inventory);
                line.setStatus(StatusRecebimento.RECEBIMENTO_CONCLUIDO);
            }
        }
        header.setStatus(StatusRecebimento.RECEBIMENTO_CONCLUIDO);
        headerRepository.save(header);
    }

    public ReceivingHeader buscarHeaderPorNF(String numeroNF) {
        return headerRepository.findByNumeroNotaFiscal(numeroNF)
                .orElseThrow(() -> new IllegalArgumentException("NF não encontrada."));
    }
}