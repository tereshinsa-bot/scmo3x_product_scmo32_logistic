package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.models.scmo_lgstcs.CheckInvoicesAttachmentsActionCfg;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderInvoice;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.attachment.FileToEntityBaseEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_attachment.model.FileAttachmentModel;
import ru.rightstep.scmo.models.scmo_attachment.model.FileModel;
import ru.rightstep.scmo.models.scmo_attachment.model.FileToEntitySummaryModel;
import ru.rightstep.scmo.models.scmo_attachment.service.FileToEntityService;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.*;

@Service(CheckInvoicesAttachmentsActionImpl.NAME)
public class CheckInvoicesAttachmentsActionImpl extends ServiceCommon implements IWorkflowAction<CheckInvoicesAttachmentsActionCfg, StormEntity>, IUpdateLang {

  protected static final String NAME = "CheckInvoicesAttachmentsActionImpl";

  @Autowired
  private FileToEntityService fileToEntityService;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Проверка типа вложений к накладным Заявки", "Checking the type of attachments of logistics order invoices");
    LangRU.put(NAME + ".description", "Проверка типа вложений к накладным Заявки", "Checking the type of attachments of logistics order invoices");
  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(CheckInvoicesAttachmentsActionImpl.class.getSimpleName());
  }

  @Override
  public Class<CheckInvoicesAttachmentsActionCfg> getActionClass() {
    return CheckInvoicesAttachmentsActionCfg.class;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LogisticsOrder.class.isAssignableFrom(c);
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    CheckInvoicesAttachmentsActionCfg cfg = (CheckInvoicesAttachmentsActionCfg) action;
    if (cfg == null || cfg.totalAmountBasicCurrency == null) {
      return;
    }

    List<LogisticsOrderInvoice> invoices = StormEntity.asList(LogisticsOrderInvoice.class, usr, "",
      new Search().eqUnquoted("logisticsorder_id", objectId));
    for (LogisticsOrderInvoice invoice : invoices) {
      if (invoice.totalamount_basic_currency == null || invoice.totalamount_basic_currency.compareTo(cfg.totalAmountBasicCurrency) < 0) {
        continue;
      }
      List<Long> ids = new ArrayList<>();
      FileToEntitySummaryModel fileModel = fileToEntityService.getFileToEntitySummaryModel(LogisticsOrderInvoice.class, Arrays.asList(invoice), null);
      Map<String, FileModel> fileModels = fileModel.getFileValuesMapByEntityId(invoice.id);
      if (fileModels != null) {
        for (FileModel fm : fileModels.values()) {
          for (FileAttachmentModel att : fm.getAttachments()) {
            ids.add(att.getId());
          }
        }
      }
      if (ids.isEmpty()) {
        throw new ApplicationException("Переход не выполнен, так как отсутствует вложение соответствующего типа в Товарных накладных/инвойсах.");
      }
      boolean isDocumentExist = entityManager
        .createQuery("select e from FileToEntityBaseEntity e where e.id in (:ids)", FileToEntityBaseEntity.class)
        .setParameter("ids", ids)
        .getResultStream()
        .map(FileToEntityBaseEntity::getClassifier)
        .map(EntityBase::getId)
        .anyMatch(id -> id.equals(invoice.classifier_id));
      if (!isDocumentExist) {
        throw new ApplicationException("Переход не выполнен, так как отсутствует вложение соответствующего типа в Товарных накладных/инвойсах.");
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
