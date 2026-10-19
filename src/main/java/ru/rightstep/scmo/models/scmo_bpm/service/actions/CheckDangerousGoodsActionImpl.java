package ru.rightstep.scmo.models.scmo_bpm.service.actions;

import ru.rightstep.core.utils.SyntheticId;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.HttpRequestHelper;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.ppm.PurchaseOrderEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.base.LoaderData;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_bpm.BProcessDocument;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Действие "Проверка классов опасности ТМЦ"
 */
@Service(CheckDangerousGoodsActionImpl.SERVICE_CODE)
public class CheckDangerousGoodsActionImpl extends AbstractBPActionImpl<ActionAbstract<?>> implements IUpdateLang {

  public static final String SERVICE_CODE = "CheckDangerousGoodsAction";


  private static final String ERR_DANGEROUS_GOODS = SERVICE_CODE + ".ERR_DANGEROUS_GOODS";

  @Override
  public void updateLang() {
    LangRU.put(SERVICE_CODE + ".name", "Проверка классов опасности ТМЦ", "Check of item hazard classes");
    LangRU.put(SERVICE_CODE + ".description", "Проверка классов опасности ТМЦ", "Check of item hazard classes");

    LangRU.put(ERR_DANGEROUS_GOODS,
      "Выбранные ТМЦ должны иметь одинаковый класс опасности, разделите Поступление по ЗП по классам опасности.",
      "The selected items must have the same hazard class. Break down the Receipts by Hazard Class.");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckDangerousGoodsActionImpl.class.getSimpleName());
  }

  @Override
  public Class<ActionAbstract<?>> getActionClass() {
    return null;
  }


  @Override
  protected void performActionInternal(ActionAbstract<?> action, BProcessDocument document, User usr, boolean isSilent) {
    log.debug("{} action perform start. Doc \"{}\".", SERVICE_CODE, document.presentAsSingleString());

    Long vendorId = document.contractor_id;
    if (vendorId == null && document.purchaseorder_id != null) {
      vendorId = Optional
        .ofNullable(entityManager.find(PurchaseOrderEntity.class, document.purchaseorder_id))
        .map(PurchaseOrderEntity::getContractor)
        .map(EntityBase::getId)
        .orElse(null);
    }
    if (vendorId == null) {
      return;
    }

    List<? extends LoaderData> lines = document.listBProcessDocumentLine();
    if (lines.isEmpty()) {
      return;
    }

    Set<Long> itemIds = lines.stream()
      .map(loaderData -> (Long) loaderData.getValue("item_id")).filter(Objects::nonNull)
      .collect(Collectors.toSet());
    if (itemIds.isEmpty()) {
      return;
    }

    List<Object[]> itemHazardClasses = entityManager
      .createQuery("select distinct e.item.id, e.hazardClass.id from DangerousGoodsEntity e " +
        "where e.item.id in (:itemIds) " +
        "  and e.vendor.id = :vendorId " +
        "  and e.hazardClass is not null " +
        "  and e.obsoleted is false", Object[].class)
      .setParameter("itemIds", itemIds)
      .setParameter("vendorId", vendorId)
      .getResultList();
    if (!itemHazardClasses.isEmpty()) {
      Set<Long> dangerousItemIds = itemHazardClasses.stream()
        .map(o -> (Long) o[0])
        .collect(Collectors.toSet());
      boolean notOk = dangerousItemIds.size() < itemIds.size();
      if (!notOk) {
        Set<Long> hazardClassIds = itemHazardClasses.stream()
          .map(o -> (Long) o[1])
          .collect(Collectors.toSet());
        notOk = hazardClassIds.size() > 1;
      }
      if (notOk) {
        Locale locale = HttpRequestHelper.getCurrentLocale();
        throw new ApplicationException(getLabel(ERR_DANGEROUS_GOODS, locale));
      }
    }

    log.debug("{} action perform end. Doc \"{}\".", SERVICE_CODE, document.presentAsSingleString());
  }

  @Override
  protected void revertActionInternal(ActionAbstract<?> action, BProcessDocument document, User usr, boolean isSilent) {
  }

}
