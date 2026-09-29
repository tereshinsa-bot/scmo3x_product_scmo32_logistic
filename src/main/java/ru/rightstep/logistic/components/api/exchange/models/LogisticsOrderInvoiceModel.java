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
	private BigDecimal amount_basic_currency; //Сумма в рублях без НДС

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
	private LocalDateTime date_document; //Дата документа

	@XmlAttribute() //
	private String document_number; //Номер документа

	@KeyMapping(entity = LogisticsOrderEntity.class, internal = "logisticsorder_id", refObject = LogisticsOrderRoot.NAME)
	@ModelFieldDescription(stormColumn = "logisticsorder_id")
	private RefModel logisticsorder; //Логистическая заявка
	@JsonIgnore
	@XmlTransient
	private Long logisticsorder_id; //Логистическая заявка

	@XmlAttribute() //
	private Integer number; //Номер

	@KeyMapping(entity = TaxEntity.class, internal = "tax_id", refObject = TaxRoot.NAME)
	@ModelFieldDescription(stormColumn = "tax_id")
	private RefModel tax; //НДС, %
	@JsonIgnore
	@XmlTransient
	private Long tax_id; //НДС, %

	@XmlAttribute()
	private BigDecimal total_amount; //Сумма в рублях с НДС

	@XmlAttribute()
	private BigDecimal totalamount_basic_currency; //Сумма в рублях с НДС

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public BigDecimal getAmount_basic_currency() {
		return amount_basic_currency;
	}

	public void setAmount_basic_currency(BigDecimal amount_basic_currency) {
		this.amount_basic_currency = amount_basic_currency;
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

	public LocalDateTime getDate_document() {
		return date_document;
	}

	public void setDate_document(LocalDateTime date_document) {
		this.date_document = date_document;
	}

	public String getDocument_number() {
		return document_number;
	}

	public void setDocument_number(String document_number) {
		this.document_number = document_number;
	}

	public RefModel getLogisticsorder() {
		return logisticsorder;
	}

	public void setLogisticsorder(RefModel logisticsorder) {
		this.logisticsorder = logisticsorder;
	}

	public Long getLogisticsorder_id() {
		return logisticsorder_id;
	}

	public void setLogisticsorder_id(Long logisticsorder_id) {
		this.logisticsorder_id = logisticsorder_id;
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

	public BigDecimal getTotal_amount() {
		return total_amount;
	}

	public void setTotal_amount(BigDecimal total_amount) {
		this.total_amount = total_amount;
	}

	public BigDecimal getTotalamount_basic_currency() {
		return totalamount_basic_currency;
	}

	public void setTotalamount_basic_currency(BigDecimal totalamount_basic_currency) {
		this.totalamount_basic_currency = totalamount_basic_currency;
	}
}
