package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.CreatePaymentScheduleActionConfigEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_ppm.PaymentSchedule.PAYMENT_TYPE;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormFieldGroup;
import ru.rightstep.scmo.storm.annotation.StormFixedSelect;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;

@StormLang(ru = "Конфигурация действия Добавить в Журнал платежей", en = "Create payment schedule action config")
public class CreatePaymentScheduleActionConfig extends ActionAbstract<CreatePaymentScheduleActionConfigEntity> {

	@StormColumn(orderNum = 10, useOnCreate = true, useOnCopy = true)
	@StormLang(ru = "Тип платежа", en = "Payment type")
	@StormFieldGroup(fieldGroupName = ActionAbstract.Mode.SETTINGS)
	@StormFixedSelect(enumClass = PAYMENT_TYPE.class)
	@StormValidator(js = "function(x,o,oo) {return (o.payment_type == null || !o.payment_type.length || o.payment_type.trim().length < 1) ? \"@{Required_@@_Обязательное поле}@\" : true ;}")
	@StormJPA("paymentType")
	public String payment_type;

}
