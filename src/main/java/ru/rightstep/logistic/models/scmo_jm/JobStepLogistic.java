package ru.rightstep.logistic.models.scmo_jm;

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

import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_jm.JobStepLog;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.base.StormEntity;

import java.util.Locale;
import java.util.Optional;

public class JobStepLogistic extends AbstractStormExtension<JobStepLog> {

  @Override
  public void initRecord(StormEntity model, Long copyFromId, UserBase usr, Locale locale) {
    super.initRecord(model, copyFromId, usr, locale);
    JobStepLog m = (JobStepLog) model;
    m.status_id = Storm.getBean(StatusTransitionService.class).getInitStatusId(StatusAllowedJobStepLog.class, usr);
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    switch (mef.field_name) {
      case "status_id":
        mef.ref_entity = Optional.ofNullable(MetaEntity.getForEntityClass(StatusAllowedJobStepLog.class)).map(i -> i.id).orElse(null);
        break;
    }
  }

}
