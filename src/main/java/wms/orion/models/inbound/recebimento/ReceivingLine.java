package wms.orion.models.inbound.recebimento;

import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.Getter;
import lombok.Setter;
import wms.orion.models.inbound.enums.StatusRecebimento;
import jakarta.persistence.*;
import wms.orion.models.repositories.ReceivingHeaderRepository;

import java.util.List;

@Entity
@Table(name = "inb_receiving_line")
@Getter
@Setter
public class ReceivingLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne
    @JsonBackReference
    @JoinColumn(name = "header_id", nullable = false)
    private ReceivingHeader header;
    private String sku;
    private int quantidadeEsperada;
    private int quantidadeRecebida = 0;
    private String lote;
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private StatusRecebimento status;


}