package ru.rightstep.logistic.models.scmo_ppm;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import javax.persistence.EntityManager;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.ppm.PaymentScheduleLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.domain.entity.mdm.CashFlowBidgetItemEntity;
import ru.rightstep.scmo.domain.entity.mdm.CostCenterEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_mdm.CashFlowBidgetItem;
import ru.rightstep.scmo.models.scmo_mdm.Contract;
import ru.rightstep.scmo.models.scmo_mdm.ContractorContact;
import ru.rightstep.scmo.models.scmo_mdm.CostCenter;
import ru.rightstep.scmo.models.scmo_ppm.PaymentOrder;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;

@StormLang(ru = "Журнал платежей", en = "Payment schedule")
@StormEntityConfig(disableCreate = true, disableEdit = true, disableSave = true, disableDelete = true, disableCopy = true, disableBulkUpdate = true)
public class PaymentScheduleLogistic extends AbstractStormExtension<PaymentSchedule> {

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "Документ исполнения", en = "Leverage document")
	@StormEntityRef(lazyLinkTo = LeverageDocument.class)
	@StormValidator(required = true, screenRequired = true)
	public Long document_id;

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "Дата ДИ", en = "Date leverage document")
	@StormValidator(required = true, screenRequired = true)
	@StormJPA("document_createDate")
	public LocalDateTime date_document;

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "Тип услуг", en = "Type leverage document")
	@StormFixedSelect(enumClass = LeverageDocument.DOCUMENT_TYPE.class)
	@StormValidator(required = true, screenRequired = true)
	@StormJPA("document_documentType")
	public String documentType;

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "Статус ДИ", en = "Status leverage document")
	@StormEntityRef(lazyLinkTo = WorkflowStep.class)
	@StormValidator(required = true, screenRequired = true)
	@StormJPA("document_workflowStep_id")
	public Long workflowStep_id;

	@StormColumn(useOnEdit = false, widgetType = StormColumn.widget.datepicker)
	@StormLang(ru = "ФД завершения ДИ", en = "Actual end date leverage document")
	@StormValidator(required = true, screenRequired = true)
	@StormJPA("document_dateActualEnd")
	public LocalDateTime dateActualEnd;

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "№ Платежного поручения", en = "Payment order")
	@StormEntityRef(lazyLinkTo = PaymentOrder.class, isMultiple = true)
	@StormValidator(required = true, screenRequired = true)
	@StormJPA("paymentschedule_paymentorderList_ids")
	public String paymentorder_ids;

	@StormColumn(useOnEdit = false, isPersisted = false, widgetType = StormColumn.widget.datepicker)
	@StormLang(ru = "Дата платежного поручения", en = "Date payment order")
	@StormValidator(required = true, screenRequired = true)
	public LocalDateTime date_payment_order;

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "Договор (в ДИ)", en = "Contract leverage document")
	@StormEntityRef(lazyLinkTo = Contract.class)
	@StormValidator(required = true, screenRequired = true)
	public Long document_contract_id;

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "Ответственный", en = "Contact leverage document")
	@StormEntityRef(lazyLinkTo = ContractorContact.class)
	@StormValidator(required = true, screenRequired = true)
	@StormJPA("document_contractorContact_id")
	public Long contractorContact_id;

	@StormColumn(useOnEdit = false, isPersisted = false)
	@StormLang(ru = "МВЗ", en = "Cost center")
	@StormEntityRef(lazyLinkTo = CostCenter.class)
	@StormValidator(required = true, screenRequired = true)
	public Long costcenter_id;

	@StormColumn(useOnEdit = false, isPersisted = false)
	@StormLang(ru = "Статья БДДС", en = "Cash flow bidget item")
	@StormEntityRef(lazyLinkTo = CashFlowBidgetItem.class)
	public Long cashflowbidgetitem_id;





	/** {@inheritDoc} */
	@Override
	public Class<? extends EntityBase> getJPAEntityClass() {
		return PaymentScheduleLogisticEntity.class;
	}

	/** {@inheritDoc} */
	@Override
	public String getMappedByField() {
		return "paymentschedule";
	}

	@Override
	public void overrideColEach(MetaEntityField mef) {
		super.overrideColEach(mef);
		switch (mef.field_name) {
		case "str_code":
			mef.order_num = 10;
			mef.use_on_table = false;
			mef.show_on_detail = true;
			break;
		case "document_id":
			mef.order_num = 20;
			break;
		case "date_document":
			mef.order_num = 30;
			break;
		case "documentType":
			mef.order_num = 40;
			break;
		case "payment_type":
			mef.order_num = 50;
			break;
		case "date_due":
			mef.order_num = 60;
			break;
		case "date_payment":
			mef.order_num = 70;
			break;
		case "workflowStep_id":
			mef.order_num = 80;
			break;
		case "dateActualEnd":
			mef.order_num = 90;
			break;
		case "paymentorder_ids":
			mef.order_num = 100;
			break;
		case "date_payment_order":
			mef.order_num = 110;
			break;
		case "currency_id":
			mef.order_num = 120;
			break;
		case "payment_amount":
			mef.order_num = 130;
			break;
		case "for_payment_amount":
			mef.order_num = 140;
			break;
		case "in_payment_amount":
			mef.order_num = 150;
			break;
		case "paid_amount":
			mef.order_num = 160;
			break;
		case "contractor_id":
			mef.order_num = 170;
			break;
		case "contract_id":
			mef.order_num = 180;
			break;
		case "document_contract_id":
			mef.order_num = 190;
			break;
		case "contractorContact_id":
			mef.order_num = 200;
			break;
		case "costcenter_id":
			mef.order_num = 210;
			break;
		case "cashflowbidgetitem_id":
			mef.order_num = 220;
			break;
		case "tax_id":
			mef.order_num = 230;
			break;
		default:
			mef.order_num = 10000;
			mef.use_on_table = false;
			mef.show_on_detail = false;
			break;
		}
	}

	@Override
	public void afterFillModelList(EntityManager em, List<? extends EntityBase> entities, List<?> models, Contexts context) {

		super.afterFillModelList(em, entities, models, context);

		if (models == null) {
			return;
		}

		for (Object m : models) {
			if (m instanceof PaymentSchedule) {
				PaymentSchedule model = (PaymentSchedule) m;
				Long costCenterId = null;
				Long cashFlowBidgetItemId = null;
				PaymentScheduleLogisticEntity enPaymentScheduleLogistic = em
						.createQuery("select e from PaymentScheduleLogisticEntity e where e.paymentschedule.id = :pId", PaymentScheduleLogisticEntity.class)
						.setParameter("pId", model.getId())
						.setMaxResults(1)
						.getSingleResult()
						;
				if (enPaymentScheduleLogistic != null) {
					for (TransportationLogViewEntity enTransportationLogView : enPaymentScheduleLogistic.getDocument().getLines()) {
						LogisticsOrderEntity enLogisticsOrder = enTransportationLogView.getLogisticsorder();
						if (enLogisticsOrder == null) {
							continue; // Какая-то фигня
						}

						if (!Objects.equals(costCenterId, -1L)) {
							Long docCostCenterId = null;
							CostCenterEntity enCostCenter = enLogisticsOrder.getCostcenter();
							if (enCostCenter != null) {
								docCostCenterId = enCostCenter.getId();
							}
							if (costCenterId == null) {
								costCenterId = docCostCenterId;
							} else if (!Objects.equals(docCostCenterId, costCenterId)) {
								costCenterId = -1L; // Признак того, что значения МВЗ разные
							}
						}

						if (!Objects.equals(cashFlowBidgetItemId, -1L)) {
							Long docCashFlowBidgetItemId = null;
							CashFlowBidgetItemEntity enCashFlowBidgetItem = enLogisticsOrder.getCashflowbidgetitem();
							if (enCashFlowBidgetItem != null) {
								docCashFlowBidgetItemId = enCashFlowBidgetItem.getId();
							}
							if (cashFlowBidgetItemId == null) {
								cashFlowBidgetItemId = docCashFlowBidgetItemId;
							} else if (!Objects.equals(docCashFlowBidgetItemId, cashFlowBidgetItemId)) {
								cashFlowBidgetItemId = -1L; // Признак того, что значения Статья БДДС разные
							}
						}

						if (Objects.equals(costCenterId, -1L) && Objects.equals(cashFlowBidgetItemId, -1L)) {
							break; // Больше нечего искать
						}
					}
				}

				model.externalCols.put("costcenter_id", (costCenterId == null || costCenterId == -1L ? null : costCenterId));
				model.externalCols.put("cashflowbidgetitem_id", (cashFlowBidgetItemId == null || cashFlowBidgetItemId == -1L ? null : cashFlowBidgetItemId));
			}
		}
	}

}
