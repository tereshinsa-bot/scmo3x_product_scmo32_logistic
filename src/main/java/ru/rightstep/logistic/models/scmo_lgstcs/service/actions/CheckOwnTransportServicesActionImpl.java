package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentServiceEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LeverageDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.util.List;

import static java.lang.Boolean.TRUE;

@Service(CheckOwnTransportServicesActionImpl.NAME)
public class CheckOwnTransportServicesActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckOwnTransportServicesActionImpl";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка по Собственному транспорту - Проверка Детализации", "Own Transport check - Services check");
    LangRU.put(NAME + ".description", "Проверка по Собственному транспорту - Проверка Детализации", "Own Transport check - Services check");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckOwnTransportServicesActionImpl.class.getSimpleName());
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
    if (document == null) {
      return;
    }
    // Если у ДИ транспортировки Вид транспортировки имеет Тип транспортировки с Самовывоз = Да, то не проверять Детализацию
    if (LeverageDocument.DOCUMENT_TYPE.TR.equals(document.getDocumentType()) &&
      document.getTransportationType() != null && TRUE.equals(document.getTransportationType().getSelfdelivery())) {
      return;
    }
    if (!TRUE.equals(document.getOwnTransport())) {
      List<LeverageDocumentServiceEntity> services = document.getLeverageDocumentServices();
      boolean checkServices = document.getBundle() == null || document.getBundle().getDocuments().size() < 2;
      if (checkServices && (services == null || services.isEmpty())) {
        throw new ApplicationException("Необходимо заполнить вкладку \"Детализация\".");
      }
      services.stream().filter(s -> s.getQty() == null || BigDecimal.ZERO.equals(s.getQty()) || s.getCost() == null)
        .findAny().ifPresent(s -> {
          throw new ApplicationException("Существует незаполненный Тариф во вкладке \"Детализация\".");
        });
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
