package ru.rightstep.logistic.domain.entity.mlm;

/*-
 * #%L
 * RightStep SCMO
 * %%
 * Copyright (C) ООО «Райтстеп»
 * %%
 * Права на данное программное обеспечение (программу для ЭВМ) защищены законодательно.
 *
 * Запуск, копирование, модификация, доработка, передача программы, целиком или частично, в том числе ее
 * исполнимых или исходных кодов  и  сопроводительной  документации  и  других элементов,  а также любое
 * другое использование программы, возможны только с разрешения правообладателя.
 *
 * Любое нарушение прав правообладателя может повлечь серьезную гражданскую и уголовную ответственность.
 * #L%
 */

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mlm.WarehouseEntity;

import jakarta.persistence.*;

@Entity
@Table(name="mlm_warehouselogistic", uniqueConstraints = @UniqueConstraint(columnNames = "warehouse_id"))
public class WarehouseLogisticEntity extends EntityBase {

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "warehouse_id")
	private WarehouseEntity warehouse; //Референс на основную сущность

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "contractor_address_id")
	private ContractorAddressEntity contractorAddress; //Ссылка на адрес контрагента


	@Transient
	public ContractorEntity getContractor() {
		if (this.getWarehouse() == null || this.getWarehouse().getMlmNode() == null ||
			this.getWarehouse().getMlmNode().getView() == null || this.getWarehouse().getMlmNode().getView().getSite() == null) {
			return null;
		}
		return this.getWarehouse().getMlmNode().getView().getSite().getContractor();
	}


	public WarehouseEntity getWarehouse() {
		return warehouse;
	}

	public void setWarehouse(WarehouseEntity warehouse) {
		this.warehouse = warehouse;
	}

	public ContractorAddressEntity getContractorAddress() {
		return contractorAddress;
	}

	public void setContractorAddress(ContractorAddressEntity contractorAddress) {
		this.contractorAddress = contractorAddress;
	}
}