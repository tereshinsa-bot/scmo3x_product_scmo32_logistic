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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentPackageEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderPackages;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service(SetDocPackageContainerIdentifiersActionImpl.NAME)
public class SetDocPackageContainerIdentifiersActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "SetDocPackageContainerIdentifiersActionImpl";

  @Autowired
  private LogisticsOrderService logisticsOrderService;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Установить идентификаторы тарных мест для дополнительных мест", "Set identifiers for additional packages");
    LangRU.put(NAME + ".description", "Установить идентификаторы тарных мест для дополнительных мест", "Set identifiers for additional packages");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(SetDocPackageContainerIdentifiersActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LeverageDocument.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    LeverageDocumentEntity document = entityManager.find(LeverageDocumentEntity.class, objectId);
    if (document == null ||
      document.getLeverageDocumentPackages() == null || document.getLeverageDocumentPackages().isEmpty()) {
      return;
    }
    Map<Long, List<LeverageDocumentPackageEntity>> docPckMap = document.getLeverageDocumentPackages().stream()
      .filter(pck -> pck.getLogisticsOrder() != null)
      .filter(pck -> StringUtils.isBlank(pck.getContainerIdentifier()))
      .collect(Collectors.groupingBy(pck -> pck.getLogisticsOrder().getId()));
    for (Long loId : docPckMap.keySet()) {
      List<LeverageDocumentPackageEntity> pcks = docPckMap.get(loId).stream()
        .sorted(Comparator.comparing(LeverageDocumentPackageEntity::getNumber)).collect(Collectors.toList());
      String[] lastIdentifier = document.getLeverageDocumentPackages().stream()
        .filter(pck -> pck.getLogisticsOrder() != null && pck.getLogisticsOrder().getId().equals(loId))
        .map(LeverageDocumentPackageEntity::getContainerIdentifier).filter(StringUtils::isNotBlank)
        .filter(idf -> idf.indexOf('/') > 0 && idf.indexOf('/') < idf.length() - 1)
        .map(idf -> idf.split("/"))
        .max(Comparator.comparing(arr -> {
          try {
            return Long.parseLong(arr[0]);
          } catch (NumberFormatException e) {
            return 0L;
          }
        }))
        .orElse(null);
      long idx = 0L;
      String tail;
      if (lastIdentifier != null) {
        try {
          idx = Long.parseLong(lastIdentifier[0]);
        } catch (NumberFormatException e) {
        }
        tail = lastIdentifier[1];
      } else {
        tail = String.format("%s - %s", 0, pcks.get(0).getLogisticsOrder().getCode());
      }
      for (LeverageDocumentPackageEntity pck : pcks) {
        pck.setContainerIdentifier(String.format("%s/%s", ++idx, tail));
        if (pck.getLogisticsorderPackage() != null) {
          LogisticsOrderPackages loPck = StormEntity.findByID(LogisticsOrderPackages.class, pck.getLogisticsorderPackage().getId());
          if (loPck != null) {
            loPck.containerIdentifier = pck.getContainerIdentifier();
            StormResult res = loPck.save(usr, true, true, null);
            if (!res.wasSuccessful()) {
              throw new ApplicationException(res.getLastMessage());
            }
          }
        }
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
