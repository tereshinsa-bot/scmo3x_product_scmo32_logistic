package ru.rightstep.logistic.models.scmo_mdm;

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

import ru.rightstep.logistic.domain.entity.mdm.ApprovalEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.models.scmo_mdm.ContractorContact;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

/**
 * Список отчетов, включаемых в слайд шоу
 *
 * @author vch
 */
@StormCachedEntity
@StormLang(en = "Approval dictionary", ru = "Справочник согласующих")
@StormEntityConfig(defaultOrder = {
		@StormDefaultOrder(column = "objectEntity_id"),
		@StormDefaultOrder(column = "order_num")
	}
)
public class Approval extends StormEntityJPA<ApprovalEntity> {

  @StormColumn(orderNum = 10, useOnCreate = true, useOnCopy = true)
  @StormValidator(required = true, screenRequired = true)
  @StormLang(en = "Order num", ru = "№ по порядку")
  @StormJPA("orderNum")
  public Integer order_num;

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true, useOnLookup = true, useInSingleString = true)
  @StormLang(ru = "Обозначение", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true, useOnLookup = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Description")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvDescription)
  public String description;

  @StormColumn(orderNum = 40)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;

  @StormColumn(orderNum = 50, useOnCreate = true, useOnCopy = true)
  @StormValidator(required = true, screenRequired = true)
  @StormLang(ru = "Контрагент", en = "Contractor")
  @StormEntityRef(lazyLinkTo = Contractor.class)
  @StormJPA("contractorContact_contractor_id")
  public Long contractor_id;

  @StormColumn(orderNum = 60, useOnCreate = true, useOnCopy = true)
  @StormValidator(required = true, screenRequired = true)
  @StormLang(ru = "Контактное лицо", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class,
      backFilterJS = "bf().eqUnq('!contractor_id', 0 || O.contractor_id).eq('!obsoleted', 'false').endBf")
  public Long contractorContact_id;

  @StormColumn(orderNum = 70, useOnCreate = true, useOnCopy = true)
  @StormValidator(required = true, screenRequired = true)
  @StormLang(ru = "Объект", en = "Meta Entity")
  @StormEntityRef(lazyLinkTo = MetaEntity.class)
  public Long objectEntity_id;
}


