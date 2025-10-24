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

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.interfaces.IUpdateLang;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LeverageDocumentLineEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.StatusEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowAction;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static ru.rightstep.scmo.storm.base.StormEntity.asList;

@Service(ArchiveDocumentLinesActionImpl.NAME)
public class ArchiveDocumentLinesActionImpl extends ServiceCommon implements IWorkflowAction<ActionAbstract<?>, StormEntity>, IUpdateLang {

  protected static final String NAME = "ArchiveDocumentLinesActionImpl";

  @Autowired
  private JobLeverageService jobLeverageService;

  @Autowired
  protected StatusTransitionService stService;

  @Autowired
  private ServiceLeverageDocument serviceLeverageDocument;

  @Override
  public void updateLang() {
    LangRU.put(NAME + ".name", "Архивировать строки документа", "Archive document lines");
    LangRU.put(NAME + ".description", "Архивировать строки документа", "Archive document lines");
  }

  @Override
  public Long getActionClassId() {
    return Integer.valueOf(ArchiveDocumentLinesActionImpl.class.getSimpleName().hashCode()).longValue();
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
    if (document == null || document.getLines() == null || document.getLines().isEmpty()) {
      return;
    }

    Long statusObsoleteId = stService.getObsoleteStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    if (statusObsoleteId == null) {
      statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE); //statusService.getObsoleteStatusId();
    }
    StatusEntity statusObsolete = JPAHelper.getReference(StatusEntity.class, statusObsoleteId, entityManager);

    LeverageDocument doc = StormEntity.findByID(LeverageDocument.class, objectId);
    if (doc != null) {
      StormResult res = StormResult.emptySuccess();
      Set<ITreeView> children = doc.streamChildren()
        .filter(ch
          -> ch instanceof AbstractLeverageDocumentLine
          && ((AbstractLeverageDocumentLine) ch).logisticsorder_id != null
          && ((AbstractLeverageDocumentLine) ch).jobcomponent_id != null)
        .collect(Collectors.toSet());
      for (ITreeView line : children) {
        AbstractLeverageDocumentLine docline = (AbstractLeverageDocumentLine) line;

        // Скопировать плечо в архивную заявку и добавить в ДИ строку на эту копию
        copyLineToArchiveOrder(usr, document, docline, statusObsolete);

        line.setParentContext(true);
        res = docline.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
      // Удалить из ДИ тарные места. Эти тарные места не должны удаляться из Заявки и других ДИ.
      List<LeverageDocumentPackage> listDocPck = doc.lstLeverageDocumentPackage();
      List<Long> lgOrderPackIds = listDocPck.stream()
        .filter(f -> !f.mark)
        .map(m -> m.logisticsorderPackage_id)
        .distinct().collect(Collectors.toList());
      for (LeverageDocumentPackage docPck : listDocPck) {
        docPck.setParentContext(true);
        res = docPck.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
      // Удалить из ДИ услуги
      List<LeverageDocumentService> listDocSrv = doc.lstLeverageDocumentService();
      for (LeverageDocumentService docSrv : listDocSrv) {
        docSrv.setParentContext(true);
        res = docSrv.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
      List<LogisticsOrderPackages> loPcks = asList(LogisticsOrderPackages.class, null, "",
        new Search().in("id", lgOrderPackIds));
      for(LogisticsOrderPackages loPck:loPcks) {
        if (!loPck.mark) {
          loPck.mark = true;
          res = loPck.save(usr, false, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
        }
      }
      serviceLeverageDocument.allocateServicesAmountByPackage(doc.bundle_id, doc.id, usr);
    }
  }

  private void copyLineToArchiveOrder(UserBase usr, LeverageDocumentEntity document, AbstractLeverageDocumentLine line, StatusEntity status) {
    LogisticsOrderEntity loArchive = jobLeverageService.findOrCreateArchiveLogisticsOrder(line.logisticsorder_id, usr);
    JobComponentEntity parentJcArchive = entityManager
      .createQuery("select e from JobComponentEntity e " +
        "where e.primarydemand.id = :primarydemandId " +
        "  and e.bomLevel = 1", JobComponentEntity.class)
      .setParameter("primarydemandId", loArchive.getId())
      .getResultStream().findAny().orElse(null);
    assert parentJcArchive != null;
    JobStepEntity parentJsArchive = entityManager
      .createQuery("select e from JobStepEntity e where e.jobcomponent.id = :jcId", JobStepEntity.class)
      .setParameter("jcId", parentJcArchive.getId())
      .getResultStream().findAny().orElse(null);
    assert parentJsArchive != null;

    List<JobComponentEntity> jcs = new ArrayList<>();
    JobComponentEntity jc = entityManager.find(JobComponentEntity.class, line.jobcomponent_id);
    JobComponentEntity jcArchive = copyJobComponent(jc, parentJsArchive, loArchive, parentJcArchive);
    jcs.add(jcArchive);

    JobComponentLogisticEntity jcExtArchive = copyJobComponentLogistic(jc, jcArchive);

    List<JobStepEntity> jobSteps = jc.getJobSteps() != null ? jc.getJobSteps() : new ArrayList<>();
    for (JobStepEntity js : jobSteps) {
      boolean firstStep = (js == jobSteps.get(0));
      boolean lastStep = (js == jobSteps.get(jobSteps.size() - 1));
      JobStepEntity jsArchive = copyJobStep(js, jcArchive, status);
      if (lastStep) {
        jcArchive.setLastJobStepMlmNode(jsArchive.getMlmNode());
      }
      if (firstStep) {
        jcArchive.setFirstJobStepMlmNode(jsArchive.getMlmNode());
      }
    }

    parentJsArchive.setJobComponents(jcs);

    createDocumentLine(document, jcExtArchive);
  }

  private JobComponentEntity copyJobComponent(JobComponentEntity fromJc, JobStepEntity js, LogisticsOrderEntity lo, JobComponentEntity parentJc) {
    JobComponentEntity jcArchive = new JobComponentEntity();
    jcArchive.setComponent(fromJc.getComponent());
    jcArchive.setJobstep(js);
    jcArchive.setBomLevel(2);
    jcArchive.setPrimarydemand(lo);
    jcArchive.setQtyBom(fromJc.getQtyBom());
    jcArchive.setIsQtyFixed(fromJc.getIsQtyFixed());
    jcArchive.setItem(fromJc.getItem());
    jcArchive.setComponentItem(fromJc.getComponentItem());
    jcArchive.setDescription(fromJc.getDescription());
    jcArchive.setDwg(fromJc.getDwg());
    jcArchive.setIsMain(fromJc.getIsMain());
    jcArchive.setIssueTo(fromJc.getIssueTo());
    jcArchive.setTechparameter(fromJc.getTechparameter());
    jcArchive.setIsPrimary(fromJc.getIsPrimary());
    jcArchive.setQtyDemand(fromJc.getQtyDemand());
    jcArchive.setSubprimarydemand(parentJc.getSubprimarydemand());
    jcArchive.setQtyRequired(fromJc.getQtyRequired());
    jcArchive.setParentJobComponent(parentJc);
    jcArchive.setRootJobComponent(parentJc);
    jcArchive.setUnitmeasure(fromJc.getUnitmeasure());
    jcArchive.setOffsetTime(fromJc.getOffsetTime());
    jcArchive.setNumber(fromJc.getNumber());
    jcArchive.setRouterevisionVersion(fromJc.getRouterevisionVersion());
    jcArchive.setCriticalRatio(fromJc.getCriticalRatio());
    jcArchive.setDateDue(fromJc.getDateDue());
    jcArchive.setDateStart(fromJc.getDateStart());
    jcArchive.setDateCalcStart(fromJc.getDateCalcStart());
    jcArchive.setDateCalcEnd(fromJc.getDateCalcEnd());
    jcArchive.setStormSingleString(jcArchive.getItem().getName());
    entityManager.persist(jcArchive);
    return jcArchive;
  }

  private JobComponentLogisticEntity copyJobComponentLogistic(JobComponentEntity fromJc, JobComponentEntity toJc) {
    JobComponentLogisticEntity fromJcExt = entityManager
      .createQuery("select e from JobComponentLogisticEntity e " +
        "where e.jobcomponent.id = :jcId", JobComponentLogisticEntity.class)
      .setParameter("jcId", fromJc.getId())
      .getResultStream().findAny().orElse(null);

    JobComponentLogisticEntity toJcExt = new JobComponentLogisticEntity();
    toJcExt.setJobcomponent(toJc);
    if (fromJcExt != null) {
      toJcExt.setForeman(fromJcExt.getForeman());
      toJcExt.setContractor(fromJcExt.getContractor());
      toJcExt.setContract(fromJcExt.getContract());
      toJcExt.setTransportationType(fromJcExt.getTransportationType());
      toJcExt.setStockNode(fromJcExt.getStockNode());
      toJcExt.setContractor(fromJcExt.getContractor());
      toJcExt.setShipperContact(fromJcExt.getShipperContact());
      toJcExt.setShipperEmails(new HashSet<>(fromJcExt.getShipperEmails()));
      toJcExt.setShipperPhones(new HashSet<>(fromJcExt.getShipperPhones()));
      toJcExt.setReceiverContact(fromJcExt.getReceiverContact());
      toJcExt.setReceiverEmails(new HashSet<>(fromJcExt.getReceiverEmails()));
      toJcExt.setReceiverPhones(new HashSet<>(fromJcExt.getReceiverPhones()));
    }
    entityManager.persist(toJcExt);
    return toJcExt;
  }

  private JobStepEntity copyJobStep(JobStepEntity fromJs, JobComponentEntity jc, StatusEntity status) {
    JobStepEntity toJs = new JobStepEntity();
    toJs.setJobcomponent(jc);
    toJs.setQtyProduction(jc.getQtyProduction());
    toJs.setNumber(fromJs.getNumber());
    toJs.setDescription(fromJs.getDescription());
    toJs.setStatus(status);
    toJs.setManufacturingUnit(fromJs.getManufacturingUnit());
    toJs.setMlmNode(fromJs.getMlmNode());
    toJs.setControlPoint(fromJs.getControlPoint());
    toJs.setConfirmationCP(fromJs.getConfirmationCP());
    toJs.setSteptype(fromJs.getSteptype());
    toJs.setFinishTime(fromJs.getFinishTime());
    toJs.setStepPlaningParms(fromJs.getStepPlaningParms());
    toJs.setControlIssue(fromJs.getControlIssue());
    toJs.setAssembly(fromJs.getAssembly());
    toJs.setResourceTimeMachine(fromJs.getResourceTimeMachine());
    toJs.setIsSumResourceTimeResourcegroup(fromJs.getIsSumResourceTimeResourcegroup());
    toJs.setMainResourceType(fromJs.getMainResourceType());
    toJs.setMainResourcegroup(fromJs.getMainResourcegroup());
    toJs.setForsetupResourcegroup(fromJs.getForsetupResourcegroup());
    toJs.setSetupResourcegroup(fromJs.getSetupResourcegroup());
    toJs.setMoveTime(fromJs.getMoveTime());
    toJs.setBufferOut(fromJs.getBufferOut());
    toJs.setBufferIn(fromJs.getBufferIn());
    toJs.setQueueTime(fromJs.getQueueTime());
    toJs.setProductionTime(fromJs.getProductionTime());
//    toJs.setIsProductionTimeFixed(fromJs.getIsProductionTimeFixed());
    toJs.setFixedProductionTime(fromJs.getFixedProductionTime());
    toJs.setResourceTime(fromJs.getResourceTime());
    toJs.setIsSumResourceTime(fromJs.getIsSumResourceTime());
    toJs.setFixedResourceTime(fromJs.getFixedResourceTime());
    toJs.setSetupTime(fromJs.getSetupTime());
    toJs.setOffsetTime(fromJs.getOffsetTime());
    toJs.setDateDue(fromJs.getDateDue());
    toJs.setDateMoved(fromJs.getDateMoved());
    toJs.setDateEnd(fromJs.getDateEnd());
    toJs.setDateManEnd(fromJs.getDateManEnd());
    toJs.setDateProcessing(fromJs.getDateProcessing());
    toJs.setDateManStart(fromJs.getDateManStart());
    toJs.setDateStart(fromJs.getDateStart());
    toJs.setDateArrival(fromJs.getDateArrival());
    toJs.setDateCalcStart(fromJs.getDateCalcStart());
    toJs.setDateCalcEnd(fromJs.getDateCalcEnd());
    toJs.setCriticalRatio(fromJs.getCriticalRatio());
    toJs.setJobOperations(new ArrayList<>());
    toJs.setJobComponents(new ArrayList<>());
    String jsSS = jc.getItem().getName() + ": " + toJs.getNumber();
    toJs.setStormSingleString(jsSS);
    entityManager.persist(toJs);
    return toJs;
  }

  private void createDocumentLine(LeverageDocumentEntity document, JobComponentLogisticEntity jcExt) {
    LeverageDocumentLineEntity line = new LeverageDocumentLineEntity();
    line.setDocument(document);
    line.setJobComponentLogistic(jcExt);
    entityManager.persist(line);
  }

  @Override
  public <E extends EntityBase> void revertAction(Class<E> entityClass, Long objectId, ActionAbstract<?> action, UserBase usr, boolean isSilent) {
  }

}
