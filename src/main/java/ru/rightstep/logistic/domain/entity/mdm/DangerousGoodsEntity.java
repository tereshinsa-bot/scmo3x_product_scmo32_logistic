package ru.rightstep.logistic.domain.entity.mdm;

import ru.rightstep.core.domain.entity.DictEntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.DangerClassesEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.domain.entity.mdm.ItemEntity;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.Set;

/** Справочник Паспорта безопасности */
@Entity
@Table(name="mdm_dangerous_goods", uniqueConstraints={
		@UniqueConstraint(name="bk_mdm_dangerous_goods_str_code_idx", columnNames="str_code"),
})
public class DangerousGoodsEntity extends DictEntityBase {

	@Column(length=DESCRIPTION_LENGTH)
	private String description;

	@ManyToOne(fetch = FetchType.LAZY)
	private ClassifierEntity classifier; //Классификатор типа документа

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "hazard_class_id")
	private DangerClassesEntity hazardClass; //Класс опасности

	@Column(name="date_start")
	private LocalDateTime dateStart; //Дата начала действия

	@Column(name="date_end")
	private LocalDateTime dateEnd; //Дата окончания действия

	@ManyToMany
	@JoinTable(name = "mdm_dangerous_goods_item",
			joinColumns = @JoinColumn(name = "dangerous_goods_id"),
			inverseJoinColumns = @JoinColumn(name = "item_id")
	)
	private Set<ItemEntity> itemList; //ТМЦ множественный выбор

	@ManyToOne(fetch = FetchType.LAZY)
	private ContractorEntity vendor; //Поставщик

	@ManyToOne(fetch=FetchType.LAZY)
	private EmployeeEntity responsible; //Ответственный

	@Column
	private String container; //Тара для авиаперевозки

	@Column(length=DESCRIPTION_LENGTH)
	private String comment; //Комментарий

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public ClassifierEntity getClassifier() {
		return classifier;
	}

	public void setClassifier(ClassifierEntity classifier) {
		this.classifier = classifier;
	}

	public DangerClassesEntity getHazardClass() {
		return hazardClass;
	}

	public void setHazardClass(DangerClassesEntity hazardClass) {
		this.hazardClass = hazardClass;
	}

	public LocalDateTime getDateStart() {
		return dateStart;
	}

	public void setDateStart(LocalDateTime dateStart) {
		this.dateStart = dateStart;
	}

	public LocalDateTime getDateEnd() {
		return dateEnd;
	}

	public void setDateEnd(LocalDateTime dateEnd) {
		this.dateEnd = dateEnd;
	}

	public Set<ItemEntity> getItemList() {
		return itemList;
	}

	public void setItemList(Set<ItemEntity> itemList) {
		this.itemList = itemList;
	}

	public ContractorEntity getVendor() {
		return vendor;
	}

	public void setVendor(ContractorEntity vendor) {
		this.vendor = vendor;
	}

	public EmployeeEntity getResponsible() {
		return responsible;
	}

	public void setResponsible(EmployeeEntity responsible) {
		this.responsible = responsible;
	}

	public String getContainer() {
		return container;
	}

	public void setContainer(String container) {
		this.container = container;
	}

	public String getComment() {
		return comment;
	}

	public void setComment(String comment) {
		this.comment = comment;
	}
}
