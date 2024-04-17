package ru.rightstep.logistic.extensions;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.ppm.PaymentScheduleLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.utils.JsonHelper;
import ru.rightstep.logistic.models.scmo_ppm.service.PaymentStatementLogisticService;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_mdm.Contract;
import ru.rightstep.scmo.models.scmo_mdm.ContractorContact;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormMultiLineAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.StormResult.Action;
import ru.rightstep.scmo.storm.annotation.*;

/** Журнал платежей (расширение модуля "Логистика") */
public class PaymentScheduleLogistic extends AbstractStormExtension<PaymentSchedule> {

	private static final String ACTION_CREATED_PAYMENTSTATEMENT = "ACTION_CREATED_PAYMENTSTATEMENT";

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "Документ исполнения", en = "Leverage document")
	@StormEntityRef(lazyLinkTo = LeverageDocument.class)
	@StormValidator(required = true, screenRequired = true)
	public Long document_id;

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "Дата ДИ", en = "Date leverage document")
	@StormValidator(required = true, screenRequired = true)
	public LocalDateTime document_createDate;

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "Тип услуг", en = "Type leverage document")
	@StormFixedSelect(enumClass = LeverageDocument.DOCUMENT_TYPE.class)
	@StormValidator(required = true, screenRequired = true)
	public String document_documentType;

	@StormColumn(useOnEdit = false)
	@StormLang(ru = "Статус ДИ", en = "Status leverage document")
	@StormEntityRef(lazyLinkTo = WorkflowStep.class)
	@StormValidator(required = true, screenRequired = true)
	public Long document_workflowStep_id;

	@StormColumn(useOnEdit = false, widgetType = StormColumn.widget.datepicker)
	@StormLang(ru = "ФД завершения ДИ", en = "Actual end date leverage document")
	@StormValidator(required = true, screenRequired = true)
	public LocalDateTime document_dateActualEnd;

//	@StormColumn(useOnEdit = false, isPersisted = false)
//	@StormLang(ru = "№ Платежного поручения", en = "Payment order")
//	@StormEntityRef(lazyLinkTo = PaymentOrder.class, isMultiple = true)
//	@StormValidator(required = true, screenRequired = true)
////	@StormJPA("paymentschedule_paymentorderList_ids")
//	public String paymentorderList_ids;
	@StormColumn(useOnEdit = false, isPersisted = false)
	@StormLang(ru = "№ Платежного поручения", en = "Payment order")
	public String paymentorderList_ids;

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
	public Long document_contractorContact_id;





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
		case "document_createDate":
			mef.order_num = 30;
			break;
		case "document_documentType":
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
		case "document_workflowStep_id":
			mef.order_num = 80;
			break;
		case "document_dateActualEnd":
			mef.order_num = 90;
			break;
		case "paymentorderList_ids":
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
		case "document_contractorContact_id":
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
	public List<StormAction<?>> getAvailableActions(UserBase usr) {
		List<StormAction<?>> listAvailableActions = super.getAvailableActions(usr);
		if (listAvailableActions == null) {
			listAvailableActions = new ArrayList<StormAction<?>>();
		}

		// Сформировать Платежное заявление
		StormAction<?> createdPaymentStatement = createdPaymentStatement();
		listAvailableActions.add(createdPaymentStatement);

		return listAvailableActions;
	}

	/** Сформировать Платежное заявление */
	private StormAction<PaymentSchedule> createdPaymentStatement() {
		StormMultiLineAction<PaymentSchedule> action = new StormMultiLineAction<PaymentSchedule>(
				ACTION_CREATED_PAYMENTSTATEMENT,
				"Сформировать Платежное заявление"
				) 
		{
			@Override
			protected ResponseEntity<?> execute(List<PaymentSchedule> listModels, UserBase usr) {
				PaymentStatementLogisticService service = Storm.getBean(PaymentStatementLogisticService.class);
				try {
					service.createPaymentStatementByPaymentSchedule(listModels,usr);
					return BaseController.ok();
				} catch(Exception ex) {
					log.error(ex.getLocalizedMessage(), ex);
					StormResult stormResult = StormResult.validationError(Action.EXEC, usr, false, new ApplicationException(ex.getLocalizedMessage()));
					stormResult.sendLastMessage(usr);
					return BaseController.internalServerError(JsonHelper.objectToJsonNode(stormResult));
				}
			}
		};
		action.setNeedConfirm(true);
		return action;
	}
}
