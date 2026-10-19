package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.components.api.exchange.models.RefModel;
import ru.rightstep.logistic.components.api.exchange.models.root.ContainerRoot;
import ru.rightstep.logistic.components.api.exchange.models.root.LogisticsOrderRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.ContainerEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderPackagesEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderPackages;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlTransient;
import java.math.BigDecimal;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity = LogisticsOrderPackagesEntity.class)
@ModelDescription(stormClass = LogisticsOrderPackages.class)
public class LogisticsOrderPackagesModel extends AbstractExchangeModel {

	@KeyMapping(entity = LogisticsOrderEntity.class, internal = "logisticsOrder_id", refObject = LogisticsOrderRoot.NAME)
	@ModelFieldDescription(stormColumn = "logisticsorder_id")
	private RefModel logisticsOrder; //Логистическая заявка
	@JsonIgnore
	@XmlTransient
	private Long logisticsOrder_id; //Логистическая заявка

	@XmlAttribute()
	private Integer number; //Номер

	@XmlAttribute()
	private String code; //Маркировка места

	@KeyMapping(entity= ContainerEntity.class, internal="container_id", refObject = ContainerRoot.NAME)
	@ModelFieldDescription(stormColumn = "container_id")
	private RefModel container; //Тип тарного места
	@JsonIgnore
	@XmlTransient
	private Long container_id; //Тип тарного места

	@XmlAttribute()
	private String containerIdentifier; //Идентификатор тарного места

	@XmlAttribute()
	private BigDecimal dim_height; //Высота (мм)

	@XmlAttribute()
	private BigDecimal dim_length; //Длина (мм)

	@XmlAttribute()
	private BigDecimal dim_width; //Ширина (мм)

	@XmlAttribute()
	private BigDecimal gross_weight; //Вес БРУТТО (кг)

	@XmlAttribute()
	private BigDecimal net_weight; //Вес НЕТТО (кг)

	@XmlAttribute()
	private BigDecimal paid_weight; //Платный вес (кг)

	@XmlAttribute()
	private BigDecimal volume; //Объем (м³)

	@XmlAttribute()
	private Boolean mark; //Отметка

	@XmlAttribute()
	private Integer qty; //Кол-во таких тарных мест

	@XmlAttribute()
	private BigDecimal totalServicesAmount; //Стоимость услуг с НДС

	@XmlAttribute()
	private BigDecimal totalServicesAmountBasicCurrency; //Сумма услуг в рублях с НДС

	public RefModel getLogisticsOrder() {
		return logisticsOrder;
	}

	public void setLogisticsOrder(RefModel logisticsOrder) {
		this.logisticsOrder = logisticsOrder;
	}

	public Long getLogisticsOrder_id() {
		return logisticsOrder_id;
	}

	public void setLogisticsOrder_id(Long logisticsOrder_id) {
		this.logisticsOrder_id = logisticsOrder_id;
	}

	public Integer getNumber() {
		return number;
	}

	public void setNumber(Integer number) {
		this.number = number;
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public RefModel getContainer() {
		return container;
	}

	public void setContainer(RefModel container) {
		this.container = container;
	}

	public Long getContainer_id() {
		return container_id;
	}

	public void setContainer_id(Long container_id) {
		this.container_id = container_id;
	}

	public String getContainerIdentifier() {
		return containerIdentifier;
	}

	public void setContainerIdentifier(String containerIdentifier) {
		this.containerIdentifier = containerIdentifier;
	}

	public BigDecimal getDim_height() {
		return dim_height;
	}

	public void setDim_height(BigDecimal dim_height) {
		this.dim_height = dim_height;
	}

	public BigDecimal getDim_length() {
		return dim_length;
	}

	public void setDim_length(BigDecimal dim_length) {
		this.dim_length = dim_length;
	}

	public BigDecimal getDim_width() {
		return dim_width;
	}

	public void setDim_width(BigDecimal dim_width) {
		this.dim_width = dim_width;
	}

	public BigDecimal getGross_weight() {
		return gross_weight;
	}

	public void setGross_weight(BigDecimal gross_weight) {
		this.gross_weight = gross_weight;
	}

	public BigDecimal getNet_weight() {
		return net_weight;
	}

	public void setNet_weight(BigDecimal net_weight) {
		this.net_weight = net_weight;
	}

	public BigDecimal getPaid_weight() {
		return paid_weight;
	}

	public void setPaid_weight(BigDecimal paid_weight) {
		this.paid_weight = paid_weight;
	}

	public BigDecimal getVolume() {
		return volume;
	}

	public void setVolume(BigDecimal volume) {
		this.volume = volume;
	}

	public Boolean getMark() {
		return mark;
	}

	public void setMark(Boolean mark) {
		this.mark = mark;
	}

	public Integer getQty() {
		return qty;
	}

	public void setQty(Integer qty) {
		this.qty = qty;
	}

	public BigDecimal getTotalServicesAmount() {
		return totalServicesAmount;
	}

	public void setTotalServicesAmount(BigDecimal totalServicesAmount) {
		this.totalServicesAmount = totalServicesAmount;
	}

	public BigDecimal getTotalServicesAmountBasicCurrency() {
		return totalServicesAmountBasicCurrency;
	}

	public void setTotalServicesAmountBasicCurrency(BigDecimal totalServicesAmountBasicCurrency) {
		this.totalServicesAmountBasicCurrency = totalServicesAmountBasicCurrency;
	}
}
