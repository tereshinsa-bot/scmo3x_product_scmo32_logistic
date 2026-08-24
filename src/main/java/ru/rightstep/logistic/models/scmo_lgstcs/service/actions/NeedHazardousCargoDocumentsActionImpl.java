package ru.rightstep.logistic.models.scmo_lgstcs.service.actions;

import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.SyntheticId;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.NeedHazardousCargoDocumentsActionCfg;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.attachment.FileToEntityBaseEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_attachment.model.FileAttachmentModel;
import ru.rightstep.scmo.models.scmo_attachment.model.FileModel;
import ru.rightstep.scmo.models.scmo_attachment.model.FileToEntitySummaryModel;
import ru.rightstep.scmo.models.scmo_attachment.service.FileToEntityService;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_mdm.Classifier;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.*;

@Service(NeedHazardousCargoDocumentsActionImpl.NAME)
public class NeedHazardousCargoDocumentsActionImpl extends ServiceCommon implements IWorkflowAction<NeedHazardousCargoDocumentsActionCfg, StormEntity>, IUpdateLang {

  protected static final String NAME = "NeedHazardousCargoDocuments";

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Приложения для Опасного груза", "Applications for hazardous cargo");
    LangRU.put(NAME + ".description", "Необходим приложенный Паспорт безопасности на опасный груз", "An attached Safety Data Sheet for hazardous cargo is required");
  }

  @Override
  public <E extends EntityBase> void performAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
    if (ScmoTools.isEmptyId(objectId)) {
      return;
    }
    boolean isNeedDocument = entityManager
            .createQuery("select lo from LogisticsOrderEntity lo " +
                    "where lo.id = :loId " +
                    "  and lo.hazardous is true ", LogisticsOrderEntity.class)
            .setParameter("loId", objectId)
            .getResultStream().findAny().isPresent();
    if (isNeedDocument) {
      NeedHazardousCargoDocumentsActionCfg cfg = (NeedHazardousCargoDocumentsActionCfg) action;
      if (cfg == null || cfg.classifier_id == null) {
        throw new ApplicationException("Не указан тип документа для сопровождения опасного груза.");
      }
      List<Long> ids = new ArrayList<>();
      LogisticsOrder mainObject = StormEntity.findByID(LogisticsOrder.class, objectId);

      Map<Class<? extends StormEntity>, List<StormEntity>> parentObjectMap = new HashMap<>();
      Map<Class<? extends StormEntity>, List<StormEntity>> additionalMap = mainObject != null ? mainObject.buildLinkedObjectList() : null;
      if (additionalMap != null && !additionalMap.isEmpty()) {
        parentObjectMap.putAll(additionalMap);
      }
      List<StormEntity> objList = new ArrayList<>();
      objList.add(mainObject);
      parentObjectMap.put(LogisticsOrder.class, objList);
      FileToEntityService fileToEntityService = Storm.getBean(FileToEntityService.class);
      for (Class<? extends StormEntity> c : parentObjectMap.keySet()) {
        List<StormEntity> localObjList = parentObjectMap.get(c);
        FileToEntitySummaryModel fileModel = fileToEntityService.getFileToEntitySummaryModel(c, localObjList, null);
        for (StormEntity obj : localObjList) {
          Map<String, FileModel> models = fileModel.getFileValuesMapByEntityId(obj.getId());
          if (models != null) {
            for (FileModel fm : models.values()) {
              for (FileAttachmentModel att : fm.getAttachments()) {
                if (mainObject != null && !mainObject.fileToEntityFilter(obj, att)) {
                  continue;
                }
                ids.add(att.getId());
              }
            }
          }
        }
      }

      Classifier classifier = Classifier.findByID(Classifier.class, cfg.classifier_id);

      if (ids.isEmpty()) {
        throw new ApplicationException(String.format("Не приложен %s на опасный груз.", classifier.name));
      }

      boolean isDocumentExist = entityManager.createQuery("select a from FileToEntityBaseEntity a " +
                      "where a.id in (:ids)", FileToEntityBaseEntity.class)
              .setParameter("ids", ids)
              .getResultStream().map(FileToEntityBaseEntity::getClassifier)
              .map(EntityBase::getId)
              .anyMatch(id -> id.equals(cfg.classifier_id));

      if (!isDocumentExist) {
        throw new ApplicationException(String.format("Не приложен %s на опасный груз.", classifier.name));
      }
    }
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {

  }

  @Override
  public Long getActionClassId() {
    return SyntheticId.build(NeedHazardousCargoDocumentsActionImpl.class.getSimpleName());
  }

  @Override
  public Class<NeedHazardousCargoDocumentsActionCfg> getActionClass() {
    return NeedHazardousCargoDocumentsActionCfg.class;
  }

  @Override
  public boolean isSuitableFor(Class<?> c) {
    return LogisticsOrder.class.isAssignableFrom(c);
  }
}
