package ru.rightstep.logistic.components.api.exchange.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import ru.rightstep.core.components.api.exchange.annotation.KeyMapping;
import ru.rightstep.core.components.api.exchange.models.AbstractExchangeModel;
import ru.rightstep.core.components.api.exchange.models.RefModel;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.core.utils.LocalDateTimeAdapter;
import ru.rightstep.logistic.components.api.exchange.models.root.LogisticsOrderRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderInvoiceEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderInvoice;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelDescription;
import ru.rightstep.scmo.components.api.exchange.annotation.ModelFieldDescription;
import ru.rightstep.scmo.components.api.exchange.models.root.ClassifierRoot;
import ru.rightstep.scmo.components.api.exchange.models.root.CurrencyRoot;
import ru.rightstep.scmo.components.api.exchange.models.root.TaxRoot;
import ru.rightstep.scmo.domain.entity.mdm.CurrencyEntity;
import ru.rightstep.scmo.domain.entity.mdm.TaxEntity;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlTransient;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@XmlAccessorType(XmlAccessType.FIELD)
@KeyMapping(entity = LogisticsOrderInvoiceEntity.class)
@ModelDescription(stormClass = LogisticsOrderInvoice.class)
public class LogisticsOrderInvoiceModel extends AbstractExchangeModel {

	@XmlAttribute()
	private BigDecimal amount; //Сумма без НДС

	@XmlAttribute()
	private BigDecimal amountBasicCurrency; //Сумма в рублях без НДС

	@KeyMapping(entity = ClassifierEntity.class, internal = "classifier_id", refObject = ClassifierRoot.NAME)
	@ModelFieldDescription(stormColumn = "classifier_id")
	private RefModel classifier; //Тип документа
	@JsonIgnore
	@XmlTransient
	private Long classifier_id; //Тип документа

	@KeyMapping(entity = CurrencyEntity.class, internal = "currency_id", refObject = CurrencyRoot.NAME)
	@ModelFieldDescription(stormColumn = "currency_id")
	private RefModel currency; //Валюта
	@JsonIgnore
	@XmlTransient
	private Long currency_id; //Валюта

	@XmlAttribute()
	@XmlJavaTypeAdapter(LocalDateTimeAdapter.class)
	private LocalDateTime dateDocument; //Дата документа

	@XmlAttribute()
	private String documentNumber; //Номер документа

	@KeyMapping(entity = LogisticsOrderEntity.class, internal = "logisticsOrder_id", refObject = LogisticsOrderRoot.NAME)
	@ModelFieldDescription(stormColumn = "logisticsorder_id")
	private RefModel logisticsOrder; //Логистическая заявка
	@JsonIgnore
	@XmlTransient
	private Long logisticsOrder_id; //Логистическая заявка

	@XmlAttribute()
	private Integer number; //Номер

	@KeyMapping(entity = TaxEntity.class, internal = "tax_id", refObject = TaxRoot.NAME)
	@ModelFieldDescription(stormColumn = "tax_id")
	private RefModel tax; //НДС, %
	@JsonIgnore
	@XmlTransient
	private Long tax_id; //НДС, %

	@XmlAttribute()
	private BigDecimal totalAmount; //Сумма в рублях с НДС

	@XmlAttribute()
	private BigDecimal totalAmountBasicCurrency; //Сумма в рублях с НДС

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public BigDecimal getAmountBasicCurrency() {
		return amountBasicCurrency;
	}

	public void setAmountBasicCurrency(BigDecimal amountBasicCurrency) {
		this.amountBasicCurrency = amountBasicCurrency;
	}

	public RefModel getClassifier() {
		return classifier;
	}

	public void setClassifier(RefModel classifier) {
		this.classifier = classifier;
	}

	public Long getClassifier_id() {
		return classifier_id;
	}

	public void setClassifier_id(Long classifier_id) {
		this.classifier_id = classifier_id;
	}

	public RefModel getCurrency() {
		return currency;
	}

	public void setCurrency(RefModel currency) {
		this.currency = currency;
	}

	public Long getCurrency_id() {
		return currency_id;
	}

	public void setCurrency_id(Long currency_id) {
		this.currency_id = currency_id;
	}

	public LocalDateTime getDateDocument() {
		return dateDocument;
	}

	public void setDateDocument(LocalDateTime dateDocument) {
		this.dateDocument = dateDocument;
	}

	public String getDocumentNumber() {
		return documentNumber;
	}

	public void setDocumentNumber(String documentNumber) {
		this.documentNumber = documentNumber;
	}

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

	public RefModel getTax() {
		return tax;
	}

	public void setTax(RefModel tax) {
		this.tax = tax;
	}

	public Long getTax_id() {
		return tax_id;
	}

	public void setTax_id(Long tax_id) {
		this.tax_id = tax_id;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public void setTotalAmount(BigDecimal totalAmount) {
		this.totalAmount = totalAmount;
	}

	public BigDecimal getTotalAmountBasicCurrency() {
		return totalAmountBasicCurrency;
	}

	public void setTotalAmountBasicCurrency(BigDecimal totalAmountBasicCurrency) {
		this.totalAmountBasicCurrency = totalAmountBasicCurrency;
	}
}
