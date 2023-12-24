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

import com.fasterxml.jackson.annotation.JsonIgnore;
import ru.rightstep.scmo.models.scmo_jm.JobStep;
import ru.rightstep.scmo.models.scmo_jm.StatusAllowedJobStepLog;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;

/** Модель для расширения в модуле Логистика */
public class JobStepLog extends JobStep {

  @Override
  @JsonIgnore
  protected Class<? extends StatusAllowed> getStatusAllowedClass() {
    return StatusAllowedJobStepLog.class;
  }

}
