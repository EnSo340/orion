package wms.orion.models.repositories; // Ajuste o pacote conforme o seu projeto

import org.springframework.data.jpa.repository.JpaRepository;
import wms.orion.models.inbound.enums.StatusRecebimento;
import wms.orion.models.inventory.WarehouseInventory;

import java.util.Optional;
import java.util.List;

public interface InventoryRepository extends JpaRepository<WarehouseInventory, Long> {

    List<WarehouseInventory> findByStatusAndLocationCode(StatusRecebimento status, String locationCode);
    Optional<WarehouseInventory> findByLicensePlate(String licensePlate);
}