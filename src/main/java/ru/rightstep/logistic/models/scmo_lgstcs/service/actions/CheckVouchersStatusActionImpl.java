package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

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

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.TransportationDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.ppm.VoucherEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.stream.Collectors;

import static ru.rightstep.scmo.storm.base.StormEntity.STR_COMMA_SPACE;

@Service(CheckVouchersStatusActionImpl.NAME)
public class CheckVouchersStatusActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckVouchersStatusActionImpl";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка статуса Актов", "Checking status of Acts");
    LangRU.put(NAME + ".description", "Проверка статуса Актов", "Checking status of Acts");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckVouchersStatusActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return TransportationDocument.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null || document.getBundle() == null) {
      return;
    }

    String vouchers = document.getBundle().getVouchers().stream()
      .filter(v -> v.getStatus() != null && !v.getStatus().getIsNew() && !v.getStatus().getIsStopped())
      .map(VoucherEntity::getStormSingleString).filter(StringUtils::isNotBlank)
      .distinct().sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    if (StringUtils.isNotBlank(vouchers)) {
      String msg = String.format("Для корректировки ДИ транспортировки необходимо перевести Акты %s на редактирование.", vouchers);
      throw new ApplicationException(msg);
    }
  }

}
