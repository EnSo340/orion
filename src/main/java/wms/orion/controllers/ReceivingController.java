package wms.orion.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import wms.orion.migrations.ReceivingHeaderDTO;
import wms.orion.migrations.recebimento.ConferenciaDTO;
import wms.orion.models.inbound.recebimento.ReceivingHeader;
import wms.orion.models.inbound.recebimento.ReceivingLine;
import wms.orion.services.recebimento.ReceivingService;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/wms/inbound")
public class ReceivingController {

    private final ReceivingService receivingService;

    public ReceivingController(ReceivingService receivingService) {
        this.receivingService = receivingService;
    }

    @PostMapping("/nf")
    public ResponseEntity<?> processarNovaNotaFiscal(@RequestBody ReceivingHeaderDTO dto) {
        try {
            ReceivingHeader header = new ReceivingHeader();
            header.setNumeroNotaFiscal(dto.numeroNotaFiscal());
            header.setDataChegada(dto.dataChegada());

            List<ReceivingLine> lines = dto.lines().stream()
                    .map(lineDto -> {
                        ReceivingLine line = new ReceivingLine();
                        line.setSku(lineDto.sku());
                        line.setQuantidadeEsperada(lineDto.quantidadeEsperada());
                        line.setLote(lineDto.lote());
                        return line;
                    })
                    .collect(Collectors.toList());

            ReceivingHeader savedHeader = receivingService.processarNovaNotaFiscal(header, lines);
            return ResponseEntity.status(HttpStatus.CREATED).body("NF Processada. ID: " + savedHeader.getId());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @PostMapping("/conferencia")
    public ResponseEntity<String> registrarConferencia(@RequestBody ConferenciaDTO dto) {
        try {
            receivingService.registrarConferencia(dto.numeroNF(), dto.sku(), dto.quantidade(), dto.lote());
            return ResponseEntity.ok("Leitura registrada com sucesso!");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @GetMapping("/conferencia/{numeroNF}")
    public ResponseEntity<?> consultarConferencia(@PathVariable String numeroNF) {
        try {
            return ResponseEntity.ok(receivingService.buscarHeaderPorNF(numeroNF));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("NF não encontrada.");
        }
    }

    @GetMapping("/nf/{numeroNF}")
    public ResponseEntity<?> buscarNotaFiscal(@PathVariable String numeroNF) {
        Optional<ReceivingHeader> nf = receivingService.buscarPorNumeroNota(numeroNF);
        return nf.isPresent() ? ResponseEntity.ok(nf.get()) : ResponseEntity.status(404).body("Não encontrada.");
    }
}