package ru.rightstep.logistic.domain.entity.mdm;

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

import ru.rightstep.core.domain.entity.DictEntityBase;
import ru.rightstep.scmo.domain.entity.adm.StormMetaEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorContactEntity;

import javax.persistence.*;


/** Причина */
@Entity
@Table(name="mdm_approval", uniqueConstraints={
		@UniqueConstraint(name="bk_mdm_approval_str_code_idx", columnNames="str_code"),
		@UniqueConstraint(name="bk_mdm_approval_objectEntity_name_idx", columnNames={"objectEntity_id","name"}),
		@UniqueConstraint(name="bk_mdm_approval_objectEntity_contractorContact_idx", columnNames={"objectEntity_id","contractorContact_id"}),
		@UniqueConstraint(name="bk_mdm_approval_objectEntity_orderNum_idx", columnNames={"objectEntity_id","order_num"})
})
public class ApprovalEntity extends DictEntityBase {

	@Column(name="order_num", nullable = false)
	private Integer orderNum; // № по порядку

  @Column(length=DESCRIPTION_LENGTH)
  private String description;
/*
	@ManyToOne(fetch=FetchType.LAZY)
	@JoinColumn(nullable = false)
	private ContractorEntity contractor; // Контрагент
*/
	@ManyToOne(fetch=FetchType.LAZY, cascade=CascadeType.REMOVE)
	@JoinColumn(nullable = false)
	private ContractorContactEntity contractorContact; // Контрагент-Контакт

	@ManyToOne(fetch=FetchType.LAZY, cascade=CascadeType.REMOVE)
	@JoinColumn(nullable = false)
	private StormMetaEntity objectEntity; // Объект

	public Integer getOrderNum() {
		return orderNum;
	}

	public void setOrderNum(Integer orderNum) {
		this.orderNum = orderNum;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}
/*
	public ContractorEntity getContractor() {
		return contractor;
	}

	public void setContractor(ContractorEntity contractor) {
		this.contractor = contractor;
	}
*/
	public ContractorContactEntity getContractorContact() {
		return contractorContact;
	}

	public void setContractorContact(ContractorContactEntity contractorContact) {
		this.contractorContact = contractorContact;
	}

	public StormMetaEntity getObjectEntity() {
		return objectEntity;
	}

	public void setObjectEntity(StormMetaEntity objectEntity) {
		this.objectEntity = objectEntity;
	}
}