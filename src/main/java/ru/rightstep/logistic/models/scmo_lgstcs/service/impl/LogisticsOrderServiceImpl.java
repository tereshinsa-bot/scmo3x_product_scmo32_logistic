package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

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

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.adm.User2GroupEntity;
import ru.rightstep.core.domain.entity.adm.UserGroupEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.scmo.base.StormEntityHelper;
import ru.rightstep.core.utils.HttpRequestHelper;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticViewEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.logistic.domain.entity.pdm.LogisticLeverageEntity;
import ru.rightstep.logistic.domain.entity.pdm.RouteRevisionLeverageViewEntity;
import ru.rightstep.logistic.domain.entity.pdm.RouteRevisionLogisticEntity;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderInvoice;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderPackages;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.logistic.models.scmo_lgstcs.model.ObjectUserGroup;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.logistic.models.scmo_mdm.ItemLog;
import ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults;
import ru.rightstep.logistic.models.scmo_pdm.LogisticLeverage;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.logistic.models.scmo_pdm.service.IRouteRevisionServiceLogistic;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.adm.StormMetaEntity;
import ru.rightstep.scmo.domain.entity.adm.UserEntity;
import ru.rightstep.scmo.domain.entity.bpm.AbstractWorkflowEntity;
import ru.rightstep.scmo.domain.entity.bpm.WorkflowStepEntity;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.ManufacturingUnitEntity;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.domain.entity.mlm.ResourceGroupEntity;
import ru.rightstep.scmo.domain.entity.mlm.SiteEntity;
import ru.rightstep.scmo.domain.entity.pdm.ComponentEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteRevisionEntity;
import ru.rightstep.scmo.domain.entity.pdm.StepTypeEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageLinkEntity;
import ru.rightstep.scmo.events.TransactionAfterCommitEvent;
import ru.rightstep.scmo.events.TransactionAfterCompleteEvent;
import ru.rightstep.scmo.models.scmo_adm.MetaEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_dm.PrimaryDemand;
import ru.rightstep.scmo.models.scmo_dm.service.PrimaryDemandService;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_jm.JobOrderVisible;
import ru.rightstep.scmo.models.scmo_jm.service.JStepLoadService;
import ru.rightstep.scmo.models.scmo_jm.service.JobComponentService;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.StatusTransition;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusService;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_mlm.ResourceType;
import ru.rightstep.scmo.models.scmo_mlm.Site;
import ru.rightstep.scmo.models.scmo_mlm.service.JobCalendarService;
import ru.rightstep.scmo.models.scmo_pdm.Component;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.scmo.models.scmo_pdm.RouteRevision;
import ru.rightstep.scmo.models.scmo_pdm.Step;
import ru.rightstep.scmo.models.scmo_pdm.service.IRouteRevisionService;
import ru.rightstep.scmo.models.scmo_pln.service.IJobBomBuilder;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.SCMOLog;
import ru.rightstep.scmo.models.scmo_sys.UserGroupComplex;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static java.lang.Boolean.TRUE;
import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity.Codes.EMERGENCY;
import static ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity.Codes.URGENT;
import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.LEVERAGE_TYPE.STORING;
import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.LEVERAGE_TYPE.TRANSPORT;
import static ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults.ERR_EMPTY_DEFAULTS;
import static ru.rightstep.scmo.models.scmo_pln.service.IJobBomBuilder.SECONDS_IN_HOUR;
import static ru.rightstep.scmo.storm.base.StormEntity.LINKED_DELIM;

@Service(LogisticsOrderService.NAME)
public class LogisticsOrderServiceImpl extends ServiceCommon implements LogisticsOrderService {

  @Autowired
  private LogisticsOrderService self;

  @Autowired
  private IDataSource dataSource;

  @Autowired
  private StatusTransitionService stService;

  @Autowired
  private StatusService statusService;

  @Autowired
  private JobCalendarService jobCalendarService;

  @Autowired
  private JStepLoadService jStepLoadService;

  @Autowired
  private IJobBomBuilder jobBomBuilder;

  @Autowired
  private JobComponentService jobComponentService;

  @Autowired
  private PrimaryDemandService primaryDemandService;

  @Autowired
  private IWorkflowService wfService;

  @Autowired
  private IEmployeeService employeeService;

  @Autowired
  private IRouteRevisionService routeRevisionService;

  @Autowired
  private IRouteRevisionServiceLogistic routeRevisionServiceLogistic;





  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void planningLogisticsOrder(Long logisticsorderId, UserBase usr) {
    if (ScmoTools.isEmptyId(logisticsorderId)) {
      return;
    }
    LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    if (logisticsOrder == null) {
      return;
    }
    List<JobComponentLogisticEntity> jclList = entityManager
      .createQuery("select e from JobComponentLogisticEntity e " +
        "where e.jobcomponent.primarydemand.id = :loId " +
        "  and e.extensionType = :type", JobComponentLogisticEntity.class)
      .setParameter("loId", logisticsorderId)
      .setParameter("type", LEVERAGE)
      .getResultList();
    for (JobComponentLogisticEntity jcl : jclList) {
      if (jcl.getJcLogView() == null || jcl.getJcLogView().getItemLogistic() == null) {
        continue;
      }
      ItemLogisticEntity itemLogistic = jcl.getJcLogView().getItemLogistic();
      if (Objects.equals(logisticsOrder.getShipper(), itemLogistic.getShipper())) {
        jcl.setShipperContact(logisticsOrder.getShipperContact());
      }
      if (Objects.equals(logisticsOrder.getReceiver(), itemLogistic.getReceiver())) {
        jcl.setReceiverContact(logisticsOrder.getReceiverContact());
      }
    }
    StormCache.remove(PrimaryDemand.class, logisticsorderId);
    PrimaryDemand pd = StormEntity.findByIDInNewTrans(PrimaryDemand.class, logisticsorderId);
    if (pd != null) {
      jobBomBuilder.runPlanningASync(usr, false, pd, 1);
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void updateRouteRevision(Long logisticsorderId, Long routerevisionId, UserBase usr) {
    if (ScmoTools.isEmptyId(logisticsorderId)) {
      return;
    }
    LogisticsOrderEntity logisticsOrderEn = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    if (logisticsOrderEn != null && logisticsOrderEn.getJcLogViews() != null) {
      logisticsOrderEn.getJcLogViews().stream()
        .map(JobComponentLogisticViewEntity::getJobComponentLogistic).filter(Objects::nonNull)
        .map(JobComponentLogisticEntity::getDocumentLines).filter(Objects::nonNull)
        .flatMap(Set::stream).findAny().ifPresent(line -> {
          throw new ApplicationException("Изменение эталонного маршрута невозможно, так как в Заявке есть Документы исполнения со старым маршрутом.");
        });
    }
    LogisticsOrder logisticsOrder = StormEntity.findByID(LogisticsOrder.class, logisticsorderId);
    if (logisticsOrder == null) {
      return;
    }
    logisticsOrder.checkChangeItem = false; //Не проверять изменение ТМЦ в строке
    logisticsOrder.routerevision_id = routerevisionId;
    StormResult res = logisticsOrder.save(usr, true, true, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getMessage());
    }
    if (routerevisionId != null) {
      self.createJobBOM(logisticsorderId, usr);
      self.planningLogisticsOrder(logisticsorderId, usr);
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void updateInsurance(Long logisticsorderId, UserBase usr) {
    if (ScmoTools.isEmptyId(logisticsorderId)) {
      return;
    }
    LogisticsOrder logisticsOrder = StormEntity.findByID(LogisticsOrder.class, logisticsorderId);
    if (logisticsOrder == null) {
      return;
    }
    boolean hasCost = entityManager
      .createQuery("select e.id from LogisticsOrderInvoiceEntity e " +
        "where e.logisticsOrder.id = :id and e.amount > 0", Long.class)
      .setParameter("id", logisticsorderId)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    if (!hasCost && logisticsOrder.insurance_id != null) {
      logisticsOrder.insurance_id = null;
      StormResult res = logisticsOrder.save(usr, true, true, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getMessage());
      }
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void overrideCol(MetaEntityField mef, LogisticsOrder model) {
    if (mef == null) {
      return;
    }
    switch (mef.field_name) {
      case "insurance_id":
        mef.use_on_edit = (mef.use_on_edit && model.hasCost);
        if (model.hasCost) {
          mef.pseudoScreenRequired = true;
        }
        break;
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void renumberPackages(Long logisticsorderId) {
    if (ScmoTools.isEmptyId(logisticsorderId)) {
      return;
    }
    List<LogisticsOrderPackagesEntity> packages = entityManager
      .createQuery("select e from LogisticsOrderPackagesEntity e " +
        "where e.logisticsOrder.id = :id " +
        "order by e.number", LogisticsOrderPackagesEntity.class)
      .setParameter("id", logisticsorderId)
      .getResultList();
    int i = 1;
    for (LogisticsOrderPackagesEntity pack : packages) {
      pack.setNumber(i++);
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void createJobBOM(Long logisticsorderId, UserBase usr) {
    if (ScmoTools.isEmptyId(logisticsorderId)) {
      return;
    }
    LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    if (lo == null || lo.getItem() == null || lo.getRouterevision() == null) {
      return;
    }

    StormResult res;
    int sn;
    try {
      sn = Integer.parseInt(lo.getItem().getCode());
    } catch (NumberFormatException e) {
      res = StormResult.processError(usr, true, LogisticLeverage.ERR_STANDARD_ROUTE_SN, lo.getStormSingleString());
      throw new ApplicationException(res.getMessage());
    }

    LogisticDefaults defaults = LogisticDefaults.obtainRO();
    if (defaults == null || defaults.model_id == null) {
      throw new ApplicationException(LangRU.get(ERR_EMPTY_DEFAULTS));
    }

    // Если уже есть ПСИ, удалим его, чтобы создать заново
    boolean bomExists = entityManager
      .createQuery("select e.id from JobStepEntity e where e.jobcomponent.primarydemand.id = :pdId", Long.class)
      .setParameter("pdId", logisticsorderId)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    if (bomExists) {
      try {
        jobComponentService.deleteByPD(logisticsorderId); //удалить ПСИ
        lo.setJobComponent(null);
        primaryDemandService.setQty(lo, lo.getQty(), false, false); //здесь создается компонент 1-го уровня
      } catch (Exception ex) {
        throw new ApplicationException(ex.getLocalizedMessage(), ex);
      }
    }

    JobComponentEntity jc = entityManager
      .createQuery("select e from JobComponentEntity e " +
        "where e.primarydemand.id = :pdId and e.bomLevel = 1", JobComponentEntity.class)
      .setParameter("pdId", logisticsorderId)
      .getResultStream().findAny().orElse(null);
    if (jc == null) {
      res = StormResult.processError(usr, true, JobOrderVisible.ERR_CANT_CREATE_BOM, "Не найден JobComponent первого уровня.", lo.getStormSingleString());
      throw new ApplicationException(res.getMessage());
    }
    createJobComponentBOM(jc, lo.getRouterevision(), defaults.model_id, sn, 2, usr);
  }

  private void createJobComponentBOM(JobComponentEntity jobComponent, RouteRevisionEntity routeRevision,
                                     Long modelId, int sn, int bomLevel, UserBase usr) {

    String msg;
    int nextBomLevel = bomLevel + 1;

    PrimaryDemandEntity pd = jobComponent.getPrimarydemand();
    Long jbprimarydemand_id = pd.getId();
    LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, jbprimarydemand_id);
    boolean useArea;
    if (bomLevel == 2) {
      RouteRevisionLogisticEntity rrl = entityManager
        .createQuery("select e from RouteRevisionLogisticEntity e where e.revision.id = :id", RouteRevisionLogisticEntity.class)
        .setParameter("id", routeRevision.getId())
        .getResultStream().findAny().orElse(null);
      useArea = rrl != null && rrl.getViewLeverage() != null &&
        (rrl.getViewLeverage().getShippingArea() != null || rrl.getViewLeverage().getDeliveryArea() != null);
    } else {
      LogisticLeverageEntity leverage = entityManager.find(LogisticLeverageEntity.class, routeRevision.getId());
      useArea = leverage != null && leverage.getTopItemLogistic() != null &&
        (leverage.getTopItemLogistic().getShippingArea() != null || leverage.getTopItemLogistic().getDeliveryArea() != null);
    }

    Long jsNewStatusId = stService.getInitStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    if (jsNewStatusId == null) {
      msg = String.format("Заход: %s %s Маршрут %s",
        LangRU.get(StatusTransition.ERR_STATUS_NEW), jobComponent.getStormSingleString(), routeRevision.getStormSingleString());
      SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.Status, msg, usr, jbprimarydemand_id);
      SCMOLog.logsToDB(usr);
      return;
    }

    jobComponent.setRouterevision(routeRevision);
    jobComponent.setRoute(routeRevision.getRoute());
    if (jobComponent.getDateDue() == null) { //такое возможно если создаем ПСИ в непланируемом статусе
      jobComponent.setDateDue(LocalDateTime.now().withNano(0));
    }

    LocalDateTime prevStartDate = jobComponent.getDateDue();
    LocalDateTime minDateStart = jobComponent.getDateDue();
    LocalDateTime jcDateCalcEnd = null;

    RouteRevision revision = dataSource.entity2Model(routeRevision, RouteRevision.class, null, null, entityManager);

    List<Step> steps = revision.listStepsByNumberDesc();

    for (int k = 0; k < steps.size(); k++) {
      Step step = steps.get(k);
      boolean lastStep = (k == 0);
      boolean firstStep = (k == (steps.size() - 1));

      msg = String.format("Начало создания захода %s компонента %s", step.number, jobComponent.getStormSingleString());
      SCMOLog.queueLogRec(7, "planning", msg, usr, jbprimarydemand_id);

      MlmNodeEntity jsMlmNode = JPAHelper.getReference(MlmNodeEntity.class, step.mlm_node_id, entityManager);

      JobStepEntity jobStep = new JobStepEntity();
      jobStep.setJobcomponent(jobComponent);
      jobStep.setQtyProduction(jobComponent.getQtyProduction());
      jobStep.setNumber(step.number);
      jobStep.setDescription(step.description);
      jobStep.setStatus(entityManager.getReference(StatusEntity.class, jsNewStatusId));
      jobStep.setManufacturingUnit(JPAHelper.getReference(ManufacturingUnitEntity.class, step.getManufacturingUnitIdRO(), entityManager));
      jobStep.setMlmNode(jsMlmNode);
      jobStep.setControlPoint(step.controlPoint != null ? step.controlPoint : false);
      jobStep.setConfirmationCP(step.confirmationCP != null ? step.confirmationCP : false);
      jobStep.setSteptype(JPAHelper.getReference(StepTypeEntity.class, step.steptype_id, entityManager));
      jobStep.setFinishTime(step.finish_time != null ? step.finish_time : BigDecimal.ZERO);
      jobStep.setStepPlaningParms(MlmNode.STEPPLANNINGPARMS.BYSTEP.name());
      jobStep.setControlIssue(Site.CONTROL_ISSUE.NOT);
      jobStep.setAssembly(JPAHelper.getReference(AssemblyEntity.class, step.assembly_id, entityManager));
      jobStep.setResourceTimeMachine(step.resource_time_machine != null ? step.resource_time_machine : BigDecimal.ZERO);
      jobStep.setIsSumResourceTimeResourcegroup(step.is_sum_resource_time_resourcegroup != null ? step.is_sum_resource_time_resourcegroup : false);
      jobStep.setMainResourceType(StringUtils.isNotBlank(step.main_resource_type) ? ResourceType.valueOf(step.main_resource_type) : null);
      jobStep.setMainResourcegroup(JPAHelper.getReference(ResourceGroupEntity.class, step.main_resourcegroup_id, entityManager));
      jobStep.setMoveTime(step.move_time.getValLocal() != null ? step.move_time.getValLocal() : BigDecimal.ZERO);
      jobStep.setBufferOut(BigDecimal.ZERO);
      jobStep.setBufferIn(BigDecimal.ZERO);
      jobStep.setQueueTime(BigDecimal.ZERO);
      jobStep.setProductionTime(step.production_time != null ? step.production_time : BigDecimal.ZERO);
//      jobStep.setIsProductionTimeFixed(step.is_production_time_fixed != null ? step.is_production_time_fixed : false);
      jobStep.setFixedProductionTime(step.fixed_production_time == null ? BigDecimal.ZERO : step.fixed_production_time);
      jobStep.setResourceTime(step.resource_time != null ? step.resource_time : BigDecimal.ZERO);
      jobStep.setIsSumResourceTime(step.getIsSumResourceTimeRO());
      jobStep.setFixedResourceTime(step.fixed_resource_time != null ? step.fixed_resource_time : BigDecimal.ZERO);
      jobStep.setSetupTime(step.setup_time != null ? step.setup_time : BigDecimal.ZERO);
      jobStep.setOffsetTime(step.offset_time != null ? step.offset_time : BigDecimal.ZERO);

      StormResult res = calcJobStep(jobStep, prevStartDate, jobStep.getQtyProduction(), jobComponent, usr, lastStep, false);
      if (!res.wasSuccessful()) {
        // Удаляем отвязанные компоненты
//        deleteOldJobComponent(usr, jbprimarydemand_id, listOldJobComponent);
        msg = String.format("Ошибка сохранения захода %s Маршрут %s",
          jobComponent.getStormSingleString(), routeRevision.getStormSingleString());
        SCMOLog.queueLogRec(2, "planning", msg, usr, jbprimarydemand_id);
        SCMOLog.logsToDB(usr);
        return;
      }

      jobStep.setJobOperations(new ArrayList<>());
      jobStep.setJobComponents(new ArrayList<>());

      String jsSS = jobComponent.getItem().getName() + ": " + jobStep.getNumber();
      jobStep.setStormSingleString(jsSS);

      entityManager.persist(jobStep);

      if (lastStep) {
        jobComponent.setLastJobStepMlmNode(jsMlmNode);
        jcDateCalcEnd = jobStep.getDateCalcEnd();
      }
      if (firstStep) {
        jobComponent.setFirstJobStepMlmNode(jsMlmNode);
      }

      // Компоненты
      List<JobComponentEntity> jcs = new ArrayList<>();
      List<Component> components = step.listPrimaryComponents();
      for (Component component : components) {
        if (component.getSkipBOMRO()) {
          continue;
        }
        // Расчет количества к производству
        BigDecimal qty_required = component.calcComponentQty(jobStep.getQtyProduction());

        JobComponentEntity childJobComponent = new JobComponentEntity();
        childJobComponent.setComponent(entityManager.getReference(ComponentEntity.class, component.id));
        childJobComponent.setJobstep(jobStep);
        childJobComponent.setBomLevel(bomLevel);
        childJobComponent.setPrimarydemand(pd);
        childJobComponent.setQtyBom(component.qty);
        childJobComponent.setIsQtyFixed(component.is_qty_fixed);
        childJobComponent.setItem(entityManager.getReference(ItemEntity.class, component.component_item_id));
//          childJobComponent.setComponentItem(childJobComponent.getItem());
        childJobComponent.setComponentItem(null);
        childJobComponent.setDescription(component.description);
        childJobComponent.setDwg(component.dwg_id != null ? entityManager.getReference(ItemEntity.class, component.dwg_id) : null);
        childJobComponent.setIsMain(component.isMain);
        childJobComponent.setIssueTo(Component.ISSUE_TO.valueOf(component.issueTo));
        if (component.techparameter_id != null) {
          childJobComponent.setTechparameter(entityManager.getReference(TechParameterComponentEntity.class, component.techparameter_id));
        }
        childJobComponent.setIsPrimary(true);
        childJobComponent.setQtyDemand(childJobComponent.calcProductionQty(jobComponent.getQtyDemand()));
        if (jobComponent.getSubprimarydemand() != null) {
          childJobComponent.setSubprimarydemand(jobComponent.getSubprimarydemand());
        }
        childJobComponent.setQtyRequired(qty_required);
        childJobComponent.setParentJobComponent(jobComponent);
        childJobComponent.setRootJobComponent(StormEntityHelper.coalesce(jobComponent.getRootJobComponent(), jobComponent));
        childJobComponent.setUnitmeasure(entityManager.getReference(UnitMeasureEntity.class, component.unitmeasure_id));
        childJobComponent.setOffsetTime(component.offset_time != null ? component.offset_time : BigDecimal.ZERO);
        childJobComponent.setNumber(component.number);
        LocalDateTime arrivalDate = jobStep.getDateArrival();
        Long mlmNodeId = jobStep.getMlmNodeId();

        if (childJobComponent.getOffsetTime() != null && childJobComponent.getOffsetTime().compareTo(BigDecimal.ZERO) != 0) {
          MlmNode mlmNode = MlmNode.findByIDRO(MlmNode.class, mlmNodeId);
          Long calendarId = mlmNode.getJobCalendarIdRO();
          long tmpSec = jobCalendarService.toSec(arrivalDate, calendarId, null, mlmNode.id);
          tmpSec = tmpSec +
            (childJobComponent.calcOffset(qty_required).multiply(SECONDS_IN_HOUR)).longValue();
          childJobComponent.setDateDue(jobCalendarService.fromSecFwd(tmpSec, calendarId, null, mlmNode.id));
          if (childJobComponent.getDateDue() == null) {
            msg = String.format("Ошибка сохранения компонента %s Маршрут %s ошибка вычисления времени смещения компонента",
              childJobComponent.getStormSingleString(), routeRevision.getStormSingleString());
            SCMOLog.queueLogRec(2, "planning", msg, usr, jbprimarydemand_id);
            SCMOLog.logsToDB(usr);
            childJobComponent.setDateDue(arrivalDate);
          }
        } else {
          childJobComponent.setDateDue(arrivalDate);
        }
        childJobComponent.setDateStart(childJobComponent.getDateDue());
        childJobComponent.setDateCalcStart(childJobComponent.getDateDue());
        childJobComponent.setStormSingleString(childJobComponent.getItem().getName());

        entityManager.persist(childJobComponent);

        jcs.add(childJobComponent);

        RouteRevisionEntity childRevision = entityManager
          .createQuery("select rr from RouteRevisionRestrictionModelEntity e " +
            "join e.routerevision rr " +
            "where e.model.id = :modelId " +
            "  and rr.route.item.id = :itemId " +
            "  and :sn between e.snFrom and e.snTo", RouteRevisionEntity.class)
          .setParameter("modelId", modelId)
          .setParameter("itemId", childJobComponent.getItem().getId())
          .setParameter("sn", sn)
          .getResultStream().findAny().orElse(null);
        if (childRevision != null) {
          RouteRevisionLogisticEntity childRevisionExt = entityManager
            .createQuery("select e from RouteRevisionLogisticEntity e " +
              "where e.revision.id = :rrId", RouteRevisionLogisticEntity.class)
            .setParameter("rrId", childRevision.getId())
            .getResultStream().findAny().orElse(null);
          if (childRevisionExt != null) {
            JobComponentLogisticEntity childJobComponentExt = new JobComponentLogisticEntity();
            childJobComponentExt.setJobcomponent(childJobComponent);
            childJobComponentExt.setForeman(childRevisionExt.getForeman());
            childJobComponentExt.setContractor(childRevisionExt.getContractor());
            childJobComponentExt.setContract(childRevisionExt.getContract());
            childJobComponentExt.setTransportationType(childRevisionExt.getTransportationType());
            childJobComponentExt.setStockNode(childRevisionExt.getStockNode());
            if (childJobComponent.getItem() != null) {
              ItemLogisticEntity il = entityManager
                .createQuery("select e from ItemLogisticEntity e where e.item.id = :id", ItemLogisticEntity.class)
                .setParameter("id", childJobComponent.getItem().getId())
                .setMaxResults(1).getResultStream().findAny().orElse(null);
              if (il != null) {
                ContractorEntity shipper = il.getShipper();
                ContractorEntity receiver = il.getReceiver();

                // Если в эталонном маршруте (ЭМ) используются Зоны,
                // то в первом плече грузоотправитель и в последнем плече грузополучатель берутся из заявки.
                // В ЭМ они должны быть пустые.
                if (useArea && lo != null && il.getItem() != null && il.getItem().getItemtype() != null &&
                  ItemTypeEntity.Codes.LOGISTIC_LEVERAGE.equals(il.getItem().getItemtype().getCode()) &&
                  (shipper == null || receiver == null)) {

                  shipper = ScmoTools.coalesce(shipper, lo.getShipper());
                  ContractorAddressEntity shipperAddress = ScmoTools.coalesce(il.getShipperAddress(), lo.getShipperAddress());
                  receiver = ScmoTools.coalesce(receiver, lo.getReceiver());
                  ContractorAddressEntity receiverAddress = ScmoTools.coalesce(il.getReceiverAddress(), lo.getReceiverAddress());
                  if (il.getServiceType() == null || shipper == null || shipperAddress == null || receiver == null || receiverAddress == null) {
                    throw new ApplicationException("Атрибуты плеча " +
                      "\"Тип услуги\", \"Грузоотправитель\", \"Адрес грузоотправителя\", \"Грузополучатель\", \"Адрес грузополучателя\" " +
                      "не должны быть пустыми.");
                  }

                  // Подобрать или создать ТМЦ для первого и последнего плеча
                  ItemEntity itemEn = entityManager
                    .createQuery("select e.item from ItemLogisticEntity e " +
                      "where e.serviceType.id = :serviceTypeId " +
                      "  and e.shipper.id = :shipperId " +
                      "  and e.shipperAddress.id = :shipperAddressId " +
                      "  and e.receiver.id = :receiverId " +
                      "  and e.receiverAddress.id = :receiverAddressId " +
                      "  and e.item.itemtype.code = :itemType", ItemEntity.class)
                    .setParameter("serviceTypeId", il.getServiceType().getId())
                    .setParameter("shipperId", shipper.getId())
                    .setParameter("shipperAddressId", shipperAddress.getId())
                    .setParameter("receiverId", receiver.getId())
                    .setParameter("receiverAddressId", receiverAddress.getId())
                    .setParameter("itemType", ItemTypeEntity.Codes.LOGISTIC_LEVERAGE)
                    .getResultStream().findAny().orElse(null);
                  if (itemEn == null) {
                    // Аналогичного плеча нет. Создаем новую ТМЦ.
                    LogisticDefaults defaults = LogisticDefaults.obtainRO();
                    if (defaults == null || defaults.itemtypeLeverage_id == null || defaults.unitmeasure_id == null ||
                      defaults.itemplanninggroup_id == null || defaults.iteminventorygroup_id == null) {
                      throw new ApplicationException(LangRU.get(ERR_EMPTY_DEFAULTS));
                    }

                    ItemLog item = new ItemLog();
                    item.itemtype_id = defaults.itemtypeLeverage_id;
                    item.itemplanninggroup_id = defaults.itemplanninggroup_id;
                    item.iteminventorygroup_id = defaults.iteminventorygroup_id;
                    item.unitmeasure_id = defaults.unitmeasure_id;
                    item.externalCols.put("serviceType_id", il.getServiceType().getId());
                    item.externalCols.put("shipper_id", shipper.getId());
                    item.externalCols.put("shipperAddress_id", shipperAddress.getId());
                    item.externalCols.put("receiver_id", receiver.getId());
                    item.externalCols.put("receiverAddress_id", receiverAddress.getId());
                    item.name = routeRevisionServiceLogistic.calcLeverageName(item);
                    res = item.save(usr, true, false, null);
                    if (!res.wasSuccessful()) {
                      throw new ApplicationException(res.getLastMessage());
                    }
                    itemEn = entityManager.find(ItemEntity.class, item.id);

                    // Создаем новый технологический маршрут. Через JPA, чтобы не создавать ревизию по умолчанию.
                    SiteEntity site = null;
                    EmployeeEntity foreman = childJobComponentExt.getForeman();
                    if (foreman != null && foreman.getMlmNode() != null) {
                      site = foreman.getMlmNode().getSite();
                    }
                    if (site == null) {
                      site = routeRevisionServiceLogistic.getLogisticSite();
                    }
                    RouteEntity routeEn = new RouteEntity();
                    routeEn.setItem(JPAHelper.getReference(ItemEntity.class, item.id, entityManager));
                    routeEn.setName(Route.ROUTE_TYPE.LOGISTIC_ROUTE.getRuName());
                    routeEn.setRouteType(Route.ROUTE_TYPE.LOGISTIC_ROUTE);
                    routeEn.setSite(site);
                    routeEn.setIsPrimary(true);
                    routeEn.setStormSingleString(routeEn.getName());
                    entityManager.persist(routeEn);
                    Route route = dataSource.entity2Model(routeEn, Route.class, null, null, entityManager);
                    // Ревизия (плечо маршрута)
                    RouteRevisionLog rr = new RouteRevisionLog();
                    rr.route_id = route.id;
                    rr.name = routeRevisionService.nextRevisionName(route);
                    rr.routerevision_version = 0L;
                    rr.copyBOM = false; //иначе при создании будет копироваться ТСИ последней ревизии
                    rr.externalCols.put("contractor_id", getEntityId(childRevisionExt.getContractor()));
                    rr.externalCols.put("contract_id", getEntityId(childRevisionExt.getContract()));
                    rr.externalCols.put("foreman_id", getEntityId(childRevisionExt.getForeman()));
                    rr.externalCols.put("transportationType_id", getEntityId(childRevisionExt.getTransportationType()));
                    rr.externalCols.put("stockNode_id", getEntityId(childRevisionExt.getStockNode()));
                    res = rr.save(usr, true, false, null);
                    if (!res.wasSuccessful()) {
                      throw new ApplicationException(res.getLastMessage());
                    }
                  }

                  //заменить в ПСИ ТМЦ на новую
                  childJobComponent.setItem(itemEn);
                  childJobComponent.setStormSingleString(itemEn.getName());
                }


                if (childJobComponentExt.getContractor() == null &&
                  il.getServiceType() != null && STORING.equals(il.getServiceType().getLeverageType())) {
                  childJobComponentExt.setContractor(receiver);
                }
                //new HashSet<> из-зи org.hibernate.HibernateException: Found shared references to a collection: ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.receiverEmails
                if (lo != null && Objects.equals(lo.getShipper(), shipper)) {
                  childJobComponentExt.setShipperContact(lo.getShipperContact());
                  if (lo.getShipperEmails() != null && !lo.getShipperEmails().isEmpty()) {
                    childJobComponentExt.setShipperEmails(new HashSet<>(lo.getShipperEmails()));
                  }
                  if (lo.getShipperPhones() != null && !lo.getShipperPhones().isEmpty()) {
                    childJobComponentExt.setShipperPhones(new HashSet<>(lo.getShipperPhones()));
                  }
                }
                if (lo != null && Objects.equals(lo.getReceiver(), receiver)) {
                  childJobComponentExt.setReceiverContact(lo.getReceiverContact());
                  if (lo.getReceiverEmails() != null && !lo.getReceiverEmails().isEmpty()) {
                    childJobComponentExt.setReceiverEmails(new HashSet<>(lo.getReceiverEmails()));
                  }
                  if (lo.getReceiverPhones() != null && !lo.getReceiverPhones().isEmpty()) {
                    childJobComponentExt.setReceiverPhones(new HashSet<>(lo.getReceiverPhones()));
                  }
                }
              }
            }

            entityManager.persist(childJobComponentExt);
          }
          //Уходим в рекурсию
          createJobComponentBOM(childJobComponent, childRevision, modelId, sn, nextBomLevel, usr);
        }
      }

      jobStep.setJobComponents(jcs);
//      if (!zeroQty) {
//        prevJobStep = jobStep;
//        hasJobStep = true;
//      }
      prevStartDate = jobStep.getDateStart();
      if (jobStep.getDateStart() != null && minDateStart.compareTo(jobStep.getDateStart()) > 0) {
        minDateStart = jobStep.getDateStart();
      }
    }
    jobComponent.setRouterevisionVersion(routeRevision.getRouterevisionVersion());
    jobComponent.setDateStart(minDateStart);
    if (jobComponent.getQtyOutstanding().compareTo(BigDecimal.ZERO) == 0) {
      jobComponent.setCriticalRatio(null);
      jobComponent.setDateCalcEnd(jcDateCalcEnd != null ? jcDateCalcEnd : jobComponent.getDateDue());
    }
  }

  /**TODO JobBomBuilder.calcJobStep -> public
   * Расчет плановых дат захода (при отсутствии планирования по операциям)
   *
   * @param jobStep              заход
   * @param date_due             плановая дата захода
   * @param qty                  кол-во
   * @param jobComponentPlanning компонент ПСИ в котором заход
   * @param usr                  пользователь
   * @return сторм результат
   */
  private StormResult calcJobStep(JobStepEntity jobStep, LocalDateTime date_due, BigDecimal qty
    , JobComponentEntity jobComponentPlanning, UserBase usr, boolean isLastStep, boolean globalPlan) {

//    EntityManager em = this.entityManager;
    StormResult res = StormResult.emptySuccess();
    Long primarydemand_id = jobComponentPlanning.getPrimarydemand().getId();

    MlmNode mlmNode = MlmNode.findByIDRO(MlmNode.class, jobStep.getMlmNodeId());

    if (mlmNode == null) {
      SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.MlmNode
        , "Отсутствует узел ПЛМ"
          + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
        , usr, primarydemand_id);
      SCMOLog.logsToDB(usr);
      return StormResult.processError(StormResult.Action.EXEC, null, true, "Calendar error");
    }
    Long calendar_id = mlmNode.getJobCalendarIdRO();
    if (calendar_id == null) {
      SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.JobStep
        , "Отсутствует календарь узла " + mlmNode.presentAsSingleString()
          + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
        , usr, primarydemand_id);
      SCMOLog.logsToDB(usr);
      return StormResult.processError(StormResult.Action.EXEC, null, true, "Calendar error");
    }
    if (qty.compareTo(BigDecimal.ZERO) == 0) {
      if (jobStep.getDateDue() == date_due &&
        jobStep.getDateStart() != null && jobStep.getDateStart() == date_due) {
        if (!globalPlan) {
          res = jStepLoadService.delJSLoad(usr, jobStep.getId(), null, true);
        }
        if (!res.wasSuccessful()) {
          return res;
        }
      }
      if (jobStep.getDateDue() == null || jobStep.getDateDue() != date_due) {
        jobStep.setDateDue(date_due);
      }
      if (jobStep.getDateMoved() == null || jobStep.getDateMoved() != date_due) {
        jobStep.setDateMoved(date_due);
      }
      if (jobStep.getDateEnd() == null || jobStep.getDateEnd() != date_due) {
        jobStep.setDateEnd(date_due);
      }
      if (jobStep.getDateManEnd() == null || jobStep.getDateManEnd() != date_due) {
        jobStep.setDateManEnd(date_due);
      }
      if (jobStep.getDateProcessing() == null || jobStep.getDateProcessing() != date_due) {
        jobStep.setDateProcessing(date_due);
      }
      if (jobStep.getDateManStart() == null || jobStep.getDateManStart() != date_due) {
        jobStep.setDateManStart(date_due);
      }
      if (jobStep.getDateStart() == null || jobStep.getDateStart() != date_due) {
        jobStep.setDateStart(date_due);
      }
      if (jobStep.getDateArrival() == null || jobStep.getDateArrival() != date_due) {
        jobStep.setDateArrival(date_due);
      }
      if (jobComponentPlanning.getQtyOutstanding().compareTo(BigDecimal.ZERO) == 0) { // Выставить РД
        if (jobStep.getDateActualClosed() != null) {
          if (jobStep.getDateCalcStart() == null || jobStep.getDateCalcStart() != jobStep.getDateActualClosed()) {
            jobStep.setDateCalcStart(jobStep.getDateActualClosed());
          }
          if (jobStep.getDateCalcEnd() == null || jobStep.getDateCalcEnd() != jobStep.getDateActualClosed()) {
            jobStep.setDateCalcEnd(jobStep.getDateActualClosed());
          }
        } else if (jobStep.getDateActualEnd() != null) {
          if (jobStep.getDateCalcStart() == null || jobStep.getDateCalcStart() != jobStep.getDateActualEnd()) {
            jobStep.setDateCalcStart(jobStep.getDateActualEnd());
          }
          if (jobStep.getDateCalcEnd() == null || jobStep.getDateCalcEnd() != jobStep.getDateActualEnd()) {
            jobStep.setDateCalcEnd(jobStep.getDateActualEnd());
          }
        } else {
          if (jobStep.getDateCalcStart() == null || jobStep.getDateCalcStart() != jobStep.getDateDue()) {
            jobStep.setDateCalcStart(jobStep.getDateDue());
          }
          if (jobStep.getDateCalcEnd() == null || jobStep.getDateCalcEnd() != jobStep.getDateDue()) {
            jobStep.setDateCalcEnd(jobStep.getDateDue());
          }
        }
        if (jobStep.getCriticalRatio() != null) {
          jobStep.setCriticalRatio(null);
        }
        if (!globalPlan) {
          res = jStepLoadService.delJSLoad(usr, jobStep.getId(), null, false);
        }
        if (!res.wasSuccessful()) {
          return res;
        }
      }
    } else {
      long jobSec; // Счетчик рабочих секунд
      LocalDateTime tmpDate;
      boolean hasOffset = false;
      jobSec = jobCalendarService.toSec(date_due, calendar_id, null, mlmNode.id) + (jobStep.calcOffset(jobStep.getQtyProduction()).multiply(SECONDS_IN_HOUR)).longValue();
      if (jobSec <= 0L) {
        String strDate;
        if (date_due == null) {
          strDate = "0";
        } else {
          strDate = date_due.toString();
        }
        SCMOLog.queueLogRec(2, "planning"
          , "Дата " + strDate + " за пределами календаря узла " + mlmNode.presentAsSingleString()
            + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
          , usr, primarydemand_id);
        SCMOLog.logsToDB(usr);
        return StormResult.processError(StormResult.Action.EXEC, null, true, "Calendar error");
      }
      if (jobStep.getOffsetTime().compareTo(BigDecimal.ZERO) > 0) {
        hasOffset = true;
      }
/* убрал - что то я тупил - всегда окончание надо назад делать
      if (jobComponentPlanning.getBomLevel() == 1 && isLastStep) {
        tmpDate = jobCalendarService.fromSecBack(jobSec, calendar_id, null);
      } else {
        tmpDate = jobCalendarService.fromSecFwd(jobSec, calendar_id, null);
      }
 */
      tmpDate = jobCalendarService.fromSecBack(jobSec, calendar_id, null, mlmNode.id);
      // есть только один странный вариант - есть время после технологическое НО нет буфера и перемещения
      // и для такого случая date_due может быть не в раб календаре
      if (jobStep.getFinishTime().compareTo(BigDecimal.ZERO) > 0 &&
        !(jobStep.getBufferOut() != null &&
          jobStep.getBufferOut().compareTo(BigDecimal.ZERO) > 0 && !jobComponentPlanning.getFixDate()) &&
        !(jobStep.getMoveTime() != null && jobStep.getMoveTime().compareTo(BigDecimal.ZERO) > 0) &&
        !hasOffset
      ) {
        tmpDate = date_due;
      }
      if (jobStep.getDateDue() == null || !jobStep.getDateDue().equals(tmpDate)) {
        jobStep.setDateDue(tmpDate);
      }
      if (jobStep.getBufferOut() != null &&
        jobStep.getBufferOut().compareTo(BigDecimal.ZERO) != 0 && !jobComponentPlanning.getFixDate()) {
        jobSec -= jobStep.getBufferOut().multiply(SECONDS_IN_HOUR).longValue();
        if (jobSec <= 0L) {
          SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.JobStep
            , "Дата выходит за пределы календаря узла " + mlmNode.presentAsSingleString()
              + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
            , usr, primarydemand_id);
          SCMOLog.logsToDB(usr);
          return StormResult.processError(StormResult.Action.EXEC, null, true, "Calendar error");
        }
        tmpDate = jobCalendarService.fromSecBack(jobSec, calendar_id, null, mlmNode.id);
      }
      if (jobStep.getDateMoved() == null || !jobStep.getDateMoved().equals(tmpDate)) {
        jobStep.setDateMoved(tmpDate);
      }
      if (jobStep.getMoveTime() != null && jobStep.getMoveTime().compareTo(BigDecimal.ZERO) != 0) {
        jobSec -= jobStep.getMoveTime().multiply(SECONDS_IN_HOUR).longValue();
        if (jobSec <= 0L) {
          SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.JobStep
            , "Дата выходит за пределы календаря узла " + mlmNode.presentAsSingleString()
              + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
            , usr, primarydemand_id);
          SCMOLog.logsToDB(usr);
          return StormResult.processError(StormResult.Action.EXEC, null, true, "Calendar error");
        }
        tmpDate = jobCalendarService.fromSecBack(jobSec, calendar_id, null, mlmNode.id);
      }
      if (jobStep.getDateEnd() == null || !jobStep.getDateEnd().equals(tmpDate)) {
        jobStep.setDateEnd(tmpDate);
      }
      if (jobStep.getFinishTime() != null && jobStep.getFinishTime().compareTo(BigDecimal.ZERO) != 0) {
        /* по календарю берем
        jobSec -= jobStep.getFinishTime().multiply(SECONDS_IN_HOUR).longValue();
        if (jobSec <= 0L) {
          SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.JobStep
            , "Дата выходит за пределы календаря узла " + mlmNode.presentAsSingleString()
              + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
            , usr, primarydemand_id);
          SCMOLog.logsToDB(usr);
          return StormResult.processError(StormResult.Action.EXEC, null, true, "Calendar error");
        }

         */
        if (hasOffset) {
          SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.JobStep
            , "Высталено и смещение и время После "
              + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
              + " время после будет считаться по раб календарю!!! "
            , usr, primarydemand_id);
          jobSec -= jobStep.getFinishTime().multiply(SECONDS_IN_HOUR)
            .setScale(0, RoundingMode.HALF_EVEN).longValue();
        } else {
          long tmpL = jobStep.getFinishTime().multiply(SECONDS_IN_HOUR)
            .setScale(0, RoundingMode.HALF_EVEN).longValue();
          jobSec = jobCalendarService.toSec(tmpDate.minusSeconds(tmpL), calendar_id, null, mlmNode.id);
          tmpDate = jobCalendarService.fromSecBack(jobSec, calendar_id, null, mlmNode.id);
        }
      }
      if (jobStep.getDateManEnd() == null || !jobStep.getDateManEnd().equals(tmpDate)) {
        jobStep.setDateManEnd(tmpDate);
      }
      BigDecimal calcProductionTime = jobStep.calcProductionTime(jobStep.getQtyProduction())
          .multiply(SECONDS_IN_HOUR)
          ;
      jobSec -= calcProductionTime
        .divide(mlmNode.getCoefficientsProduct(), 0, RoundingMode.HALF_EVEN)
        .longValue();
      if (jobSec <= 0L) {
        SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.JobStep
          , "Дата выходит за пределы календаря узла " + mlmNode.presentAsSingleString()
            + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
          , usr, primarydemand_id);
        SCMOLog.logsToDB(usr);
        return StormResult.processError(StormResult.Action.EXEC, null, true, "Calendar error");
      }
      tmpDate = jobCalendarService.fromSecFwd(jobSec, calendar_id, null, mlmNode.id);
      if (jobStep.getDateProcessing() == null || !jobStep.getDateProcessing().equals(tmpDate)) {
        jobStep.setDateProcessing(tmpDate);
      }
      if (jobStep.getQueueTime() != null && jobStep.getQueueTime().compareTo(BigDecimal.ZERO) != 0 && !jobComponentPlanning.getFixDate()) {
        jobSec -= jobStep.getQueueTime().multiply(SECONDS_IN_HOUR).longValue();
        if (jobSec <= 0L) {
          SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.JobStep
            , "Дата выходит за пределы календаря узла " + mlmNode.presentAsSingleString()
              + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
            , usr, primarydemand_id);
          SCMOLog.logsToDB(usr);
          return StormResult.processError(StormResult.Action.EXEC, null, true, "Calendar error");
        }
        tmpDate = jobCalendarService.fromSecFwd(jobSec, calendar_id, null, mlmNode.id);
      }
      if (jobStep.getDateManStart() == null || !jobStep.getDateManStart().equals(tmpDate)) {
        jobStep.setDateManStart(tmpDate);
      }

      if (jobStep.getSetupTime() != null && jobStep.getSetupTime().compareTo(BigDecimal.ZERO) != 0) {
      /* по календарю
        jobSec -= jobStep.getSetupTime().multiply(SECONDS_IN_HOUR).longValue();
        if (jobSec <= 0L) {
          SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.JobStep
            , "Дата выходит за пределы календаря узла " + mlmNode.presentAsSingleString()
              + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
            , usr, primarydemand_id);
          SCMOLog.logsToDB(usr);
          return StormResult.processError(StormResult.Action.EXEC, null, true, "Calendar error");
        }

       */
        Long tmpL = jobStep.getSetupTime().multiply(SECONDS_IN_HOUR)
          .setScale(0, RoundingMode.HALF_EVEN).longValue();
        jobSec = jobCalendarService.toSec(tmpDate.minusSeconds(tmpL), calendar_id, null, mlmNode.id);
        tmpDate = tmpDate.minusSeconds(tmpL);//jobCalendarService.fromSecBack(jobSec, calendar_id, null, mlmNode.id); // бэк тут потому что астрономическое время
      }
      if (jobStep.getDateStart() == null || !jobStep.getDateStart().equals(tmpDate)) {
        jobStep.setDateStart(tmpDate);
      }

      if (jobStep.getBufferIn() != null && jobStep.getBufferIn().compareTo(BigDecimal.ZERO) != 0 && !jobComponentPlanning.getFixDate()) {
        jobSec -= jobStep.getBufferIn().multiply(SECONDS_IN_HOUR).longValue();
        if (jobSec <= 0L) {
          SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.JobStep
            , "Дата выходит за пределы календаря узла " + mlmNode.presentAsSingleString()
              + " в заходе компонента " + jobComponentPlanning.getStormSingleString()
            , usr, primarydemand_id);
          SCMOLog.logsToDB(usr);
          return StormResult.processError(StormResult.Action.EXEC, null, true, "Calendar error");
        }
        tmpDate = jobCalendarService.fromSecFwd(jobSec, calendar_id, null, mlmNode.id);
      }
      if (jobStep.getDateArrival() == null || !jobStep.getDateArrival().equals(tmpDate)) {
        jobStep.setDateArrival(tmpDate);
      }
    }
    SCMOLog.logsToDB(usr);
    return StormResult.emptySuccess();
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void splitLogisticsOrder(Long jobComponentLogisticId, UserBase usr) {
    LogisticsOrder lo;
    JobComponentLogisticEntity jcl = null;
    if (ScmoTools.isNotEmptyId(jobComponentLogisticId)) {
      jcl = entityManager.find(JobComponentLogisticEntity.class, jobComponentLogisticId);
      if (jcl != null && jcl.getLogisticsOrder() != null) {
        lo = StormEntity.findByID(LogisticsOrder.class, jcl.getLogisticsOrder().getId());
      } else {
        lo = null;
      }
    } else {
      lo = null;
    }
    if (lo == null) {
      throw new ApplicationException("Не найдена логистическая заявка.");
    }
    if (STORING.equals(jcl.getLeverageType())) {
      throw new ApplicationException("Плечо выделения не может быть плечом Хранения. Выберите другое плечо выделения.");
    }
    if (jcl.getStatus() == null || !jcl.getStatus().getIsNew()) {
      throw new ApplicationException("Плечо выделения должно быть в статусе Новый. Выберите другое плечо выделения.");
    }

    Integer lastBomLevel = jcl.getJobcomponent().getBomLevel();
    // Если разделение заявки происходит на первом плече маршрута или на момент разделения все плечи, до разделяемого, выполнены,
    // то переводить заявку из статуса Утвержден (шаг Выбор маршрута) на последний шаг со статусом Выполняется (шаг Дополнительные заявки).
    boolean toProcessing = !entityManager
      .createQuery("select e.id from JobComponentEntity e " +
        "join e.jobSteps js " +
        "join js.status s " +
        "where e.primarydemand.id = :pdId and e.bomLevel > :bomLevel " +
        "  and true not in (s.isCompleted, s.isClosed)", Long.class)
      .setParameter("pdId", lo.id)
      .setParameter("bomLevel", lastBomLevel)
      .getResultStream().findAny().isPresent();

    boolean splitAfterStoring = false; //плечо выделения - Транспортировка после Хранения
    JobComponentLogisticEntity prevJcl = null;
    if (TRANSPORT.equals(jcl.getLeverageType())) {
      prevJcl = jcl.getPrevJobComponentLogistic();
      if (prevJcl != null && STORING.equals(prevJcl.getLeverageType())) {
        splitAfterStoring = true;
      }
    }

    Long workflowId = wfService.getDefaultWorkflow(lo.getClass());
    Long workflowStepId = (workflowId==null)? null : wfService.getFirstStep(workflowId);
    Long initStatusId = statusService.getInitStatusId();
    Long shipperId = jcl.getShipper() != null ? jcl.getShipper().getId() : null;
    Long shipperAddressId = jcl.getShipperAddress() != null ? jcl.getShipperAddress().getId() : null;
    Long shipperContactId = jcl.getShipperContact() != null ? jcl.getShipperContact().getId() : null;
    String shipperEmailIds = null;
    if (jcl.getShipperEmails() != null) {
      shipperEmailIds = jcl.getShipperEmails().stream().map(EntityBase::getId).map(Objects::toString).collect(Collectors.joining(LINKED_DELIM));
    }
    String shipperPhoneIds = null;
    if (jcl.getShipperEmails() != null) {
      shipperPhoneIds = jcl.getShipperPhones().stream().map(EntityBase::getId).map(Objects::toString).collect(Collectors.joining(LINKED_DELIM));
    }

    if (shipperId == null || shipperAddressId == null || shipperContactId == null || shipperEmailIds == null || shipperPhoneIds == null) {
      throw new ApplicationException("На плече дробления укажите грузоотправителя, адрес грузоотправителя, ответственного грузоотправителя, его телефон и e-mail.");
    }

    Integer codeNumber = getLastChildOrderCodeNumber(lo, entityManager);
    // Дочерняя заявка 1
    codeNumber++;
    LogisticsOrder childLo1 = StormEntity.copyEntity(lo, new LogisticsOrder(), f -> true);
    childLo1.str_code = lo.str_code + "_" + codeNumber;
    childLo1.parent_primarydemand_id = lo.id;
    childLo1.item_id = null;
    childLo1.route_id = null;
    childLo1.routerevision_id = null;
    childLo1.shipper_id = shipperId;
    childLo1.shipper_address_id = shipperAddressId;
    childLo1.shipper_contact_id = shipperContactId;
    childLo1.shipper_email_ids = shipperEmailIds;
    childLo1.shipper_phone_ids = shipperPhoneIds;
    childLo1.status_id = initStatusId;
    if (workflowId != null) {
      childLo1.workflowStep_workflow_id = workflowId;
      childLo1.workflowStep_id = workflowStepId;
    }
    StormResult res = childLo1.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }
    // Копирование плеч в ДЗ1
    int maxBomLevel = splitAfterStoring ? lastBomLevel + 1 : lastBomLevel;
    copyJobBOM(lo.id, childLo1.id, maxBomLevel, 0, usr, entityManager);

    List<LogisticsOrderPackages> packageList = StormEntity.asList(LogisticsOrderPackages.class, usr, "number",
      new Search().eqUnquoted("logisticsorder_id", lo.id));

    // Дочерняя заявка 2, копия ДЗ1. Создавать, только если есть тарные места.
    boolean createChild2 = packageList.stream().anyMatch(pck -> !pck.mark);
    LogisticsOrder childLo2;
    if (createChild2) {
      codeNumber++;
      childLo2 = StormEntity.copyEntity(lo, new LogisticsOrder(), f -> true);
      childLo2.str_code = lo.str_code + "_" + codeNumber;
      childLo2.parent_primarydemand_id = lo.id;
      childLo2.item_id = null;
      childLo2.route_id = null;
      childLo2.routerevision_id = null;
      childLo2.shipper_id = shipperId;
      childLo2.shipper_address_id = shipperAddressId;
      childLo2.shipper_contact_id = shipperContactId;
      childLo2.shipper_email_ids = shipperEmailIds;
      childLo2.shipper_phone_ids = shipperPhoneIds;
      childLo2.status_id = initStatusId;
      if (workflowId != null) {
        childLo2.workflowStep_workflow_id = workflowId;
        childLo2.workflowStep_id = workflowStepId;
      }
      res = childLo2.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
      if (splitAfterStoring) {
        if (lastBomLevel == 2) {
          // Берем только плечи Хранение и Транспортировка после хранения
          copyJobBOM(lo.id, childLo2.id, lastBomLevel + 1, 0, usr, entityManager);
        } else {
          // Скопировать только заход компонента 1-го уровня, требуется для дальнейшего копирования состава
          copyJobBOM(lo.id, childLo2.id, 1, 0, usr, entityManager);
          // Скопировать плечи Хранение и Транспортировка после хранения
          copyJobBOM(lo.id, childLo2.id, lastBomLevel + 1, lastBomLevel - 1, usr, entityManager);
        }
      }
    } else {
      childLo2 = null;
    }

    // Остановить плечи в исходной заявке
    Long stoppedStatusId = stService.getStoppedStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    List<JobLeverage> jobLeverages = StormEntity.asList(JobLeverage.class, usr, "index",
      new Search()
        .eqUnquoted("primarydemand_id", lo.id)
        .gt("bom_level", "1")
        .lte("bom_level", lastBomLevel.toString()));
    for (JobLeverage leverage : jobLeverages) {
      leverage.status_id = stoppedStatusId;
      res = leverage.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
    }

    // Перевод плеча Хранения, которое перед плечом выделения (Транспортировки), в статус Выполнен, если выполнен ДИ поставки
    if (splitAfterStoring) {
      if (prevJcl.getStoringDocument() != null &&
        prevJcl.getStoringDocument().getStatus() != null && prevJcl.getStoringDocument().getStatus().getIsProcessing()) {
        Long statusCompletedId = stService.getCompletedStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
        if (statusCompletedId == null) {
          throw new ApplicationException(StatusTransition.ERR_STATUS_COMPLETED);
        }
        JobLeverage prevLeverage = StormEntity.findByID(JobLeverage.class, prevJcl.getJobcomponent().getId());
        assert prevLeverage != null;
        prevLeverage.status_id = statusCompletedId;
        res = prevLeverage.save(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      }
    }

    // Перенос тарных мест в дочерние заявки
    // В ДЗ1 берутся тарные места с Отметка=Да, в ДЗ2 - с Отметка=Нет
    int num1 = 1;
    int num2 = 1;
    for (LogisticsOrderPackages fromPck : packageList) {
      LogisticsOrderPackages toPck = StormEntity.copyEntity(fromPck, new LogisticsOrderPackages(), f -> true);
      toPck.logisticsorder_id = fromPck.mark || !createChild2 ? childLo1.id : childLo2.id;
      toPck.number = fromPck.mark ? num1++ : num2++;
      toPck.mark = true;
      res = toPck.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
      // Исходная заявка
      fromPck.mark = true;
      res = fromPck.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
    }

    // Копирование инвойсов в дочерние заявки
    List<LogisticsOrderInvoice> invoiceList = StormEntity.asList(LogisticsOrderInvoice.class, usr, "",
      new Search().eqUnquoted("logisticsorder_id", lo.id));
    for (LogisticsOrderInvoice fromInvoice : invoiceList) {
      LogisticsOrderInvoice toInvoice = StormEntity.copyEntity(fromInvoice, new LogisticsOrderInvoice(), f -> true);
      toInvoice.logisticsorder_id = childLo1.id;
      res = toInvoice.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
      if (createChild2) {
        toInvoice = StormEntity.copyEntity(fromInvoice, new LogisticsOrderInvoice(), f -> true);
        toInvoice.logisticsorder_id = childLo2.id;
        res = toInvoice.save(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      }
    }

    // Перевод всех ДЗ на шаг со статусом Утвержден
    Locale locale = HttpRequestHelper.getCurrentLocale();
    Long parentWfStepId;
    if (toProcessing) {
      parentWfStepId = getWfStepId(lo.id, Status.PROCESSING, true);
    } else {
      parentWfStepId = null;
    }
    Long wfStepId = getWfStepId(lo.id, Status.APPROVED, false);
    appContext.publishEvent(new TransactionAfterCommitEvent(() -> {
      wfService.changeStep(LogisticsOrderEntity.class, childLo1.id, wfStepId, null, null, true, locale);
      if (createChild2) {
        wfService.changeStep(LogisticsOrderEntity.class, childLo2.id, wfStepId, null, null, true, locale);
      }
      if (toProcessing) {
        wfService.changeStep(LogisticsOrderEntity.class, lo.id, parentWfStepId, null, null, true, locale);
      }
    }));
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void splitChildLogisticsOrder(Long logisticsorderId, UserBase usr) {
    LogisticsOrderEntity loE = null;
    if (ScmoTools.isNotEmptyId(logisticsorderId)) {
      loE = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    }
    if (loE == null) {
      throw new ApplicationException("Не найдена логистическая заявка.");
    }
    if (loE.getParentPrimaryDemand() == null) {
      throw new ApplicationException("Логистическая заявка должна быть дочерней.");
    }
    if (loE.getLogOrderPackageList() == null || loE.getLogOrderPackageList().isEmpty()) {
      throw new ApplicationException("У дочерней заявки отсутствуют тарные места.");
    }
    long markedPcks = loE.getLogOrderPackageList().stream().filter(LogisticsOrderPackagesEntity::getMark).count();
    if (markedPcks == 0 || markedPcks == loE.getLogOrderPackageList().size()) {
      throw new ApplicationException("Для разделения дочерней заявки нужно отметить выделяемые тарные места.");
    }
    if (loE.getJcLogViews() != null) {
      loE.getJcLogViews().stream()
        .filter(v -> v.getStatus() == null || !v.getStatus().getIsNew())
        .findAny().ifPresent( v -> {
          throw new ApplicationException("Для разделения дочерней заявки нужно перевести все плечи исходной заявки в статус Новый.");
        });
    }

    LogisticsOrder logisticsOrder = dataSource.entity2Model(loE, LogisticsOrder.class, null, null, entityManager);
    LogisticsOrder parent = StormEntity.findByID(LogisticsOrder.class, logisticsOrder.parent_primarydemand_id);
    assert parent != null;
    Integer codeNumber = getLastChildOrderCodeNumber(parent, entityManager);
    // Дочерняя заявка N
    codeNumber++;
    LogisticsOrder childLoN = StormEntity.copyEntity(logisticsOrder, new LogisticsOrder(), f -> true);
    childLoN.str_code = parent.str_code + "_" + codeNumber;
    StormResult res = childLoN.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }

    // Копирование плеч в ДЗ N
    if (loE.getJcLogViews() != null) {
      int maxBomLevel = loE.getJcLogViews().stream()
        .map(JobComponentLogisticViewEntity::getBomLevel).filter(Objects::nonNull)
        .max(Integer::compareTo).orElse(1);
      copyJobBOM(logisticsOrder.id, childLoN.id, maxBomLevel, 0, usr, entityManager);
    }

    // Перенос тарных мест в новую дочернюю заявку. Берутся тарные места только с Отметка=Нет.
    List<LogisticsOrderPackages> packageList = StormEntity.asList(LogisticsOrderPackages.class, usr, "number",
      new Search()
        .eqUnquoted("logisticsorder_id", logisticsOrder.id)
        .eqUnquoted("mark", false)
    );
    int num = 1;
    for (LogisticsOrderPackages fromPck : packageList) {
      LogisticsOrderPackages toPck = StormEntity.copyEntity(fromPck, new LogisticsOrderPackages(), f -> true);
      toPck.logisticsorder_id = childLoN.id;
      toPck.number = num++;
      toPck.mark = true;
      res = toPck.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
      // Исходная заявка
      res = fromPck.delete(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
    }
  }

  private Long getWfStepId(Long logisticsorderId, String statusCode, boolean getLast) {
    Long statusId = StormCache.findIDByStr(Status.class, statusCode);
    Long wfStepId = getLast
      ? self.getLastWorkflowStepId(logisticsorderId, statusId)
      : self.getWorkflowStepId(logisticsorderId, statusId);
    if (wfStepId == null) {
      StatusEntity enStatus = entityManager.find(StatusEntity.class, statusId);
      String msg = String.format("Не получилось определить шаг заявки с изменением статуса на \"%s\".", enStatus.getName());
      throw new ApplicationException(msg);
    }
    return wfStepId;
  }

  private Integer getLastChildOrderCodeNumber(LogisticsOrder lo, EntityManager em) {
    return em
      .createQuery("select e.code from LogisticsOrderEntity e " +
        "where e.parentPrimaryDemand.id = :pdId and e.code is not null", String.class)
      .setParameter("pdId", lo.id)
      .getResultStream()
      .filter(code -> code.matches(lo.str_code + "_\\d+"))
      .map(item -> Integer.parseInt(item.split("_")[1]))
      .max(Integer::compareTo).orElse(0);
  }

  private void copyJobBOM(Long fromPdId, Long toPdId, int lastBomLevel, int skipBomLevels, UserBase usr, EntityManager em) {
    JobComponentEntity fromJc = null;
    JobComponentEntity toJc = null;
    List<JobComponentEntity> jcs = em
      .createQuery("select e from JobComponentEntity e " +
        "left join JobComponentLogisticEntity jcl on jcl.jobcomponent = e " +
        "where e.primarydemand.id in (:pdIds) " +
        "  and (e.bomLevel = 1 or jcl.extensionType = :extType)", JobComponentEntity.class)
      .setParameter("pdIds", Arrays.asList(fromPdId, toPdId))
      .setParameter("extType", LEVERAGE)
      .getResultList();
    if (!jcs.isEmpty()) {
      Integer bomLevel = skipBomLevels == 0 ? 1 : skipBomLevels;
      fromJc = jcs.stream()
        .filter(jc -> jc.getPrimarydemand().getId().equals(fromPdId) && Objects.equals(jc.getBomLevel(), bomLevel))
        .findAny().orElse(null);
      toJc = jcs.stream()
        .filter(jc -> jc.getPrimarydemand().getId().equals(toPdId) && Objects.equals(jc.getBomLevel(), 1))
        .findAny().orElse(null);
    }
    if (fromJc == null || toJc == null) {
      throw new ApplicationException("Не найден JobComponent для копирования состава.");
    }
    if (skipBomLevels > 0) {
      int maxBomLevel = lastBomLevel - skipBomLevels + 1;
      copyJobComponentChildren(fromJc, toJc, 2, maxBomLevel, usr, em);
    } else {
      copyJobComponentBOM(fromJc, toJc, 2, lastBomLevel, usr, em);
    }
  }

  private void copyJobComponentBOM(JobComponentEntity fromJobComponent, JobComponentEntity toJobComponent,
                                   int bomLevel, int lastBomLevel, UserBase usr, EntityManager em) {
    Long jsNewStatusId = stService.getInitStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    if (jsNewStatusId == null) {
      throw new ApplicationException("Не найден статус для инициализации захода.");
    }
    StatusEntity status = em.getReference(StatusEntity.class, jsNewStatusId);

    int nextBomLevel = bomLevel + 1;
    PrimaryDemandEntity pd = toJobComponent.getPrimarydemand();

    toJobComponent.setDateDue(fromJobComponent.getDateDue());
    toJobComponent.setRouterevisionVersion(fromJobComponent.getRouterevisionVersion());
    toJobComponent.setDateStart(fromJobComponent.getDateStart());
    toJobComponent.setCriticalRatio(fromJobComponent.getCriticalRatio());
    toJobComponent.setDateCalcEnd(fromJobComponent.getDateCalcEnd());

    List<JobStepEntity> jobSteps = fromJobComponent.getJobSteps() != null ? fromJobComponent.getJobSteps() : new ArrayList<>();
    for (JobStepEntity fromJobStep : jobSteps) {
      boolean firstStep = (fromJobStep == jobSteps.get(0));
      boolean lastStep = (fromJobStep == jobSteps.get(jobSteps.size() - 1));

      JobStepEntity toJobStep = new JobStepEntity();
      toJobStep.setJobcomponent(toJobComponent);
      toJobStep.setQtyProduction(toJobComponent.getQtyProduction());
      toJobStep.setNumber(fromJobStep.getNumber());
      toJobStep.setDescription(fromJobStep.getDescription());
      toJobStep.setStatus(status);
      toJobStep.setManufacturingUnit(fromJobStep.getManufacturingUnit());
      toJobStep.setMlmNode(fromJobStep.getMlmNode());
      toJobStep.setControlPoint(fromJobStep.getControlPoint());
      toJobStep.setConfirmationCP(fromJobStep.getConfirmationCP());
      toJobStep.setSteptype(fromJobStep.getSteptype());
      toJobStep.setFinishTime(fromJobStep.getFinishTime());
      toJobStep.setStepPlaningParms(fromJobStep.getStepPlaningParms());
      toJobStep.setControlIssue(fromJobStep.getControlIssue());
      toJobStep.setAssembly(fromJobStep.getAssembly());
      toJobStep.setResourceTimeMachine(fromJobStep.getResourceTimeMachine());
      toJobStep.setIsSumResourceTimeResourcegroup(fromJobStep.getIsSumResourceTimeResourcegroup());
      toJobStep.setMainResourceType(fromJobStep.getMainResourceType());
      toJobStep.setMainResourcegroup(fromJobStep.getMainResourcegroup());
      toJobStep.setMoveTime(fromJobStep.getMoveTime());
      toJobStep.setBufferOut(fromJobStep.getBufferOut());
      toJobStep.setBufferIn(fromJobStep.getBufferIn());
      toJobStep.setQueueTime(fromJobStep.getQueueTime());
      toJobStep.setProductionTime(fromJobStep.getProductionTime());
//      toJobStep.setIsProductionTimeFixed(fromJobStep.getIsProductionTimeFixed());
      toJobStep.setFixedProductionTime(fromJobStep.getFixedProductionTime());
      toJobStep.setResourceTime(fromJobStep.getResourceTime());
      toJobStep.setIsSumResourceTime(fromJobStep.getIsSumResourceTime());
      toJobStep.setFixedResourceTime(fromJobStep.getFixedResourceTime());
      toJobStep.setSetupTime(fromJobStep.getSetupTime());
      toJobStep.setOffsetTime(fromJobStep.getOffsetTime());
      toJobStep.setDateDue(fromJobStep.getDateDue());
      toJobStep.setDateMoved(fromJobStep.getDateMoved());
      toJobStep.setDateEnd(fromJobStep.getDateEnd());
      toJobStep.setDateManEnd(fromJobStep.getDateManEnd());
      toJobStep.setDateProcessing(fromJobStep.getDateProcessing());
      toJobStep.setDateManStart(fromJobStep.getDateManStart());
      toJobStep.setDateStart(fromJobStep.getDateStart());
      toJobStep.setDateArrival(fromJobStep.getDateArrival());
      toJobStep.setDateCalcStart(fromJobStep.getDateCalcStart());
      toJobStep.setDateCalcEnd(fromJobStep.getDateCalcEnd());
      toJobStep.setCriticalRatio(fromJobStep.getCriticalRatio());
      toJobStep.setJobOperations(new ArrayList<>());
      toJobStep.setJobComponents(new ArrayList<>());

      String jsSS = toJobComponent.getItem().getName() + ": " + toJobStep.getNumber();
      toJobStep.setStormSingleString(jsSS);

      em.persist(toJobStep);

      if (lastStep) {
        toJobComponent.setLastJobStepMlmNode(toJobStep.getMlmNode());
      }
      if (firstStep) {
        toJobComponent.setFirstJobStepMlmNode(toJobStep.getMlmNode());
      }

      // Компоненты
      List<JobComponentEntity> jcs = new ArrayList<>();
      if (bomLevel <= lastBomLevel) {
        List<JobComponentEntity> jobComponents = fromJobStep.getJobComponents() != null ? fromJobStep.getJobComponents() : new ArrayList<>();
        for (JobComponentEntity fromChildJC : jobComponents) {
          JobComponentEntity toChildJC = new JobComponentEntity();
          toChildJC.setComponent(fromChildJC.getComponent());
          toChildJC.setJobstep(toJobStep);
          toChildJC.setBomLevel(bomLevel);
          toChildJC.setPrimarydemand(pd);
          toChildJC.setQtyBom(fromChildJC.getQtyBom());
          toChildJC.setIsQtyFixed(fromChildJC.getIsQtyFixed());
          toChildJC.setItem(fromChildJC.getItem());
          toChildJC.setComponentItem(fromChildJC.getComponentItem());
          toChildJC.setDescription(fromChildJC.getDescription());
          toChildJC.setDwg(fromChildJC.getDwg());
          toChildJC.setIsMain(fromChildJC.getIsMain());
          toChildJC.setIssueTo(fromChildJC.getIssueTo());
          toChildJC.setTechparameter(fromChildJC.getTechparameter());
          toChildJC.setIsPrimary(fromChildJC.getIsPrimary());
          toChildJC.setQtyDemand(fromChildJC.getQtyDemand());
          toChildJC.setSubprimarydemand(toJobComponent.getSubprimarydemand());
          toChildJC.setQtyRequired(fromChildJC.getQtyRequired());
          toChildJC.setParentJobComponent(toJobComponent);
          toChildJC.setRootJobComponent(StormEntityHelper.coalesce(toJobComponent.getRootJobComponent(), toJobComponent));
          toChildJC.setUnitmeasure(fromChildJC.getUnitmeasure());
          toChildJC.setOffsetTime(fromChildJC.getOffsetTime());
          toChildJC.setNumber(fromChildJC.getNumber());
          toChildJC.setDateDue(fromChildJC.getDateDue());
          toChildJC.setDateStart(fromChildJC.getDateStart());
          toChildJC.setDateCalcStart(fromChildJC.getDateCalcStart());
          toChildJC.setStormSingleString(toChildJC.getItem().getName());

          em.persist(toChildJC);

          jcs.add(toChildJC);

          JobComponentLogisticEntity fromChildJCExt = em
            .createQuery("select e from JobComponentLogisticEntity e " +
              "where e.jobcomponent.id = :jcId", JobComponentLogisticEntity.class)
            .setParameter("jcId", fromChildJC.getId())
            .getResultStream().findAny().orElse(null);
          if (fromChildJCExt != null) {
            JobComponentLogisticEntity toChildJCExt = new JobComponentLogisticEntity();
            toChildJCExt.setJobcomponent(toChildJC);
            toChildJCExt.setForeman(fromChildJCExt.getForeman());
            toChildJCExt.setContractor(fromChildJCExt.getContractor());
            toChildJCExt.setContract(fromChildJCExt.getContract());
            toChildJCExt.setTransportationType(fromChildJCExt.getTransportationType());
            toChildJCExt.setStockNode(fromChildJCExt.getStockNode());
            toChildJCExt.setContractor(fromChildJCExt.getContractor());
            toChildJCExt.setShipperContact(fromChildJCExt.getShipperContact());
            toChildJCExt.setShipperEmails(new HashSet<>(fromChildJCExt.getShipperEmails()));
            toChildJCExt.setShipperPhones(new HashSet<>(fromChildJCExt.getShipperPhones()));
            toChildJCExt.setReceiverContact(fromChildJCExt.getReceiverContact());
            toChildJCExt.setReceiverEmails(new HashSet<>(fromChildJCExt.getReceiverEmails()));
            toChildJCExt.setReceiverPhones(new HashSet<>(fromChildJCExt.getReceiverPhones()));

            em.persist(toChildJCExt);
          }

          //Уходим в рекурсию
          copyJobComponentBOM(fromChildJC, toChildJC, nextBomLevel, lastBomLevel, usr, em);
        }
      }

      toJobStep.setJobComponents(jcs);
    }
  }

  private void copyJobComponentChildren(JobComponentEntity fromParentJobComponent, JobComponentEntity toParentJobComponent,
                                        int bomLevel, int lastBomLevel, UserBase usr, EntityManager em) {
    if (fromParentJobComponent.getJobSteps() == null || fromParentJobComponent.getJobSteps().isEmpty() ||
      toParentJobComponent.getJobSteps() == null || toParentJobComponent.getJobSteps().isEmpty()) {
      return;
    }
    int nextBomLevel = bomLevel + 1;
    PrimaryDemandEntity pd = toParentJobComponent.getPrimarydemand();
    JobStepEntity fromJobStep = fromParentJobComponent.getJobSteps().get(0);
    JobStepEntity toJobStep = toParentJobComponent.getJobSteps().get(0);

    List<JobComponentEntity> jcs = new ArrayList<>();
    List<JobComponentEntity> jobComponents = fromJobStep.getJobComponents() != null ? fromJobStep.getJobComponents() : new ArrayList<>();
    for (JobComponentEntity fromChildJC : jobComponents) {
      JobComponentEntity toChildJC = new JobComponentEntity();
      toChildJC.setComponent(fromChildJC.getComponent());
      toChildJC.setJobstep(toJobStep);
      toChildJC.setBomLevel(bomLevel);
      toChildJC.setPrimarydemand(pd);
      toChildJC.setQtyBom(fromChildJC.getQtyBom());
      toChildJC.setIsQtyFixed(fromChildJC.getIsQtyFixed());
      toChildJC.setItem(fromChildJC.getItem());
      toChildJC.setComponentItem(fromChildJC.getComponentItem());
      toChildJC.setDescription(fromChildJC.getDescription());
      toChildJC.setDwg(fromChildJC.getDwg());
      toChildJC.setIsMain(fromChildJC.getIsMain());
      toChildJC.setIssueTo(fromChildJC.getIssueTo());
      toChildJC.setTechparameter(fromChildJC.getTechparameter());
      toChildJC.setIsPrimary(fromChildJC.getIsPrimary());
      toChildJC.setQtyDemand(fromChildJC.getQtyDemand());
      toChildJC.setSubprimarydemand(toParentJobComponent.getSubprimarydemand());
      toChildJC.setQtyRequired(fromChildJC.getQtyRequired());
      toChildJC.setParentJobComponent(toParentJobComponent);
      toChildJC.setRootJobComponent(StormEntityHelper.coalesce(toParentJobComponent.getRootJobComponent(), toParentJobComponent));
      toChildJC.setUnitmeasure(fromChildJC.getUnitmeasure());
      toChildJC.setOffsetTime(fromChildJC.getOffsetTime());
      toChildJC.setNumber(fromChildJC.getNumber());
      toChildJC.setDateDue(fromChildJC.getDateDue());
      toChildJC.setDateStart(fromChildJC.getDateStart());
      toChildJC.setDateCalcStart(fromChildJC.getDateCalcStart());
      toChildJC.setStormSingleString(toChildJC.getItem().getName());

      em.persist(toChildJC);

      jcs.add(toChildJC);

      JobComponentLogisticEntity fromChildJCExt = em
        .createQuery("select e from JobComponentLogisticEntity e " +
          "where e.jobcomponent.id = :jcId", JobComponentLogisticEntity.class)
        .setParameter("jcId", fromChildJC.getId())
        .getResultStream().findAny().orElse(null);
      if (fromChildJCExt != null) {
        JobComponentLogisticEntity toChildJCExt = new JobComponentLogisticEntity();
        toChildJCExt.setJobcomponent(toChildJC);
        toChildJCExt.setForeman(fromChildJCExt.getForeman());
        toChildJCExt.setContractor(fromChildJCExt.getContractor());
        toChildJCExt.setContract(fromChildJCExt.getContract());
        toChildJCExt.setTransportationType(fromChildJCExt.getTransportationType());
        toChildJCExt.setStockNode(fromChildJCExt.getStockNode());
        toChildJCExt.setContractor(fromChildJCExt.getContractor());
        toChildJCExt.setShipperContact(fromChildJCExt.getShipperContact());
        toChildJCExt.setShipperEmails(new HashSet<>(fromChildJCExt.getShipperEmails()));
        toChildJCExt.setShipperPhones(new HashSet<>(fromChildJCExt.getShipperPhones()));
        toChildJCExt.setReceiverContact(fromChildJCExt.getReceiverContact());
        toChildJCExt.setReceiverEmails(new HashSet<>(fromChildJCExt.getReceiverEmails()));
        toChildJCExt.setReceiverPhones(new HashSet<>(fromChildJCExt.getReceiverPhones()));

        em.persist(toChildJCExt);
      }

      copyJobComponentBOM(fromChildJC, toChildJC, nextBomLevel, lastBomLevel, usr, em);

    }
    toJobStep.setJobComponents(jcs);
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void cancelSplitLogisticsOrder(Long logisticsorderId, UserBase usr) {
    if (ScmoTools.isEmptyId(logisticsorderId)) {
      return;
    }
    LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    if (lo == null || lo.getStatus() == null || !lo.getStatus().getIsApproved() ||
      lo.getJcLogViews() == null || lo.getJcLogViews().isEmpty()) {
      return;
    }
    boolean hasChild = entityManager
      .createQuery("select e.id from LogisticsOrderEntity e where e.parentPrimaryDemand.id = :pdId", Long.class)
      .setParameter("pdId", logisticsorderId)
      .getResultStream().findAny().isPresent();
    if (hasChild) {
      return;
    }
    List<Long> jcIds = lo.getJcLogViews().stream()
      .filter(v
        -> v.getStatus() != null && v.getFirstJobstep().getStatus().getIsStopped()
        && v.getJobComponentLogistic() != null
        && (v.getJobComponentLogistic().getDocumentLines() == null || v.getJobComponentLogistic().getDocumentLines().isEmpty()))
      .map(JobComponentLogisticViewEntity::getJobcomponent)
      .map(EntityBase::getId).collect(Collectors.toList());
    if (jcIds.isEmpty()) {
      return;
    }

    Long initStatusId = stService.getInitStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    if (initStatusId == null) {
      initStatusId = statusService.getInitStatusId();
    }
    List<JobLeverage> jobLeverages = StormEntity.asList(JobLeverage.class, usr, "bom_level desc", new Search().in("id", jcIds));
    for (JobLeverage leverage : jobLeverages) {
      leverage.status_id = initStatusId;
      StormResult res = leverage.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res);
      }
    }

    // Перевод плеча Хранения, которое перед плечом выделения (Транспортировки), в статус Выполняется
    JobLeverage leverage = jobLeverages.get(0); //плечо выделения
    if (TRANSPORT.name().equals(leverage.leverageType) && leverage.jobComponentLogistic_id != null) {
      JobComponentLogisticEntity jcl = entityManager.find(JobComponentLogisticEntity.class, leverage.jobComponentLogistic_id);
      if (jcl != null) {
        JobComponentLogisticEntity prevJcl = jcl.getPrevJobComponentLogistic();
        if (prevJcl != null && STORING.equals(prevJcl.getLeverageType()) &&
          prevJcl.getStatus() != null && prevJcl.getStatus().getIsCompleted()) {
          Long statusProcessingId = stService.getProcessingStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
          if (statusProcessingId == null) {
            throw new ApplicationException(StatusTransition.ERR_STATUS_PROCESSING);
          }
          JobLeverage prevLeverage = StormEntity.findByID(JobLeverage.class, prevJcl.getId());
          assert prevLeverage != null;
          prevLeverage.status_id = statusProcessingId;
          StormResult res = prevLeverage.save(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res);
          }
        }
      }
    }
  }

  //TODO вместо нескольких запросов к БД использовать список плеч jclViews и проверять по нему
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public StormResult validateRoute(Long logisticsorderId, UserBase usr) {
    LogisticsOrderEntity lo = null;
    if (ScmoTools.isNotEmptyId(logisticsorderId)) {
      lo = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    }
    if (lo == null) {
      return StormResult.processError(StormResult.Action.EXEC, usr, false, "Не найдена логистическая заявка.");
    }
    if (lo.getShipper() == null || lo.getShipperAddress() == null || lo.getReceiver() == null || lo.getReceiverAddress() == null) {
      return StormResult.emptySuccess();
    }
    Long loShipperId = lo.getShipper().getId();
    Long loShipperAddressId = lo.getShipperAddress().getId();
    Long loReceiverId = lo.getReceiver().getId();
    Long loReceiverAddressId = lo.getReceiverAddress().getId();
    List<JobComponentLogisticViewEntity> jclViews = new ArrayList<>(); //список плеч заявки, отсортированный по №п/п
    if (lo.getJcLogViews() != null) {
      jclViews = lo.getJcLogViews().stream()
        .filter(v
          -> v.getBomLevel() != null && v.getBomLevel() > 1
          && LEVERAGE.equals(v.getJobComponentLogistic().getExtensionType()))
        .sorted(Comparator.comparing(v -> ((JobComponentLogisticViewEntity) v).getBomLevel()).reversed())
        .collect(Collectors.toList());
    }

    boolean duplicate = entityManager
      .createQuery("select count(*) from TransportationLogViewEntity e " +
        "join e.itemLogistic il " +
        "where e.bomLevel > 1 and e.logisticsorder.id = :pdId " +
        "  and e.jobComponentLogistic.extensionType = :type " +
        "group by il.serviceType, il.shipper, il.shipperAddress, il.receiver, il.receiverAddress " +
        "having count(*) > 1", Long.class)
      .setParameter("pdId", logisticsorderId)
      .setParameter("type", LEVERAGE)
      .getResultStream().findAny().isPresent();
    if (duplicate) {
      return StormResult.processError(StormResult.Action.EXEC, usr, false,
        "В маршруте не должны быть указаны два плеча с одинаковыми атрибутами Тип услуги, Грузоотправитель с адресом, Грузополучатель с адресом."
      );
    }

    Integer maxLevel = entityManager
      .createQuery("select coalesce(max(e.jobcomponent.bomLevel), 0) from JobComponentLogisticEntity e " +
        "where e.jobcomponent.primarydemand.id = :pdId and e.extensionType = :type", Integer.class)
      .setParameter("pdId", logisticsorderId)
      .setParameter("type", LEVERAGE)
      .getSingleResult();
    TransportationLogViewEntity wrongLeverage = entityManager
      .createQuery("select e from TransportationLogViewEntity e " +
        "join e.itemLogistic il " +
        "join ItemLogisticEntity pil on pil.item = e.parentJobComponent.item " +
        "where e.bomLevel > 1 and e.logisticsorder.id = :pdId " +
        "  and e.jobComponentLogistic.extensionType = :type " +
        "  and (e.bomLevel = :maxLevel and (il.shipper.id <> :shipperId or il.shipperAddress.id <> :shipperAddressId) " +
        "    or e.bomLevel = 2 and (il.receiver.id <> :receiverId or il.receiverAddress.id <> :receiverAddressId) " +
        "    or e.bomLevel > 2 and (il.receiver <> pil.shipper or il.receiverAddress <> pil.shipperAddress) " +
        "    or il.serviceType.leverageType <> :transport and (il.receiver <> il.shipper or il.receiverAddress <> il.shipperAddress) " +
        "    or il.serviceType.leverageType = :transport and il.receiver = il.shipper and il.receiverAddress = il.shipperAddress) " +
        "order by e.bomLevel desc", TransportationLogViewEntity.class)
      .setParameter("pdId", logisticsorderId)
      .setParameter("type", LEVERAGE)
      .setParameter("maxLevel", maxLevel)
      .setParameter("shipperId", loShipperId)
      .setParameter("shipperAddressId", loShipperAddressId)
      .setParameter("receiverId", loReceiverId)
      .setParameter("receiverAddressId", loReceiverAddressId)
      .setParameter("transport", TRANSPORT)
      .getResultStream().findFirst().orElse(null);
    if (wrongLeverage != null) {
      String msg = "Не соблюдается правило:";
      ItemLogisticEntity itemLogistic = wrongLeverage.getItemLogistic();
      Long wlShipperId = itemLogistic.getShipper().getId();
      Long wlShipperAddressId = itemLogistic.getShipperAddress().getId();
      Long wlReceiverId = itemLogistic.getReceiver().getId();
      Long wlReceiverAddressId = itemLogistic.getReceiverAddress().getId();
      Integer number = maxLevel - wrongLeverage.getBomLevel() + 1;
      if (wrongLeverage.getBomLevel() == maxLevel &&
        (!Objects.equals(wlShipperId, loShipperId) || !Objects.equals(wlShipperAddressId, loShipperAddressId))) {
        return StormResult.processError(StormResult.Action.EXEC, usr, false,
          String.format(
            "%s Грузоотправитель и его адрес в плече с номером 1 не равны Грузоотправителю и его адресу в заявке.",
            msg));
      } else if (wrongLeverage.getBomLevel() == 2 &&
        (!Objects.equals(wlReceiverId, loReceiverId) || !Objects.equals(wlReceiverAddressId, loReceiverAddressId))) {
        return StormResult.processError(StormResult.Action.EXEC, usr, false,
          String.format(
            "%s Грузополучатель и его адрес в плече с номером %s не равны Грузополучателю и его адресу в заявке.",
            msg, number));
      } else if (!TRANSPORT.equals(itemLogistic.getServiceType().getLeverageType()) && (!Objects.equals(wlReceiverId, wlShipperId) || !Objects.equals(wlReceiverAddressId, wlShipperAddressId))) {
        return StormResult.processError(StormResult.Action.EXEC, usr, false,
          String.format("%s В плече с номером %s с типом услуги %s Грузоотправитель и его адрес не равны Грузополучателю и его адресу.",
            msg, number, itemLogistic.getServiceType().getStormSingleString()));
      } else if (TRANSPORT.equals(itemLogistic.getServiceType().getLeverageType()) && Objects.equals(wlReceiverId, wlShipperId) && Objects.equals(wlReceiverAddressId, wlShipperAddressId)) {
        return StormResult.processError(StormResult.Action.EXEC, usr, false,
          String.format("%s В плече с номером %s с типом услуги %s Грузоотправитель и его адрес равны Грузополучателю и его адресу.",
            msg, number, itemLogistic.getServiceType().getStormSingleString()));
      } else {
        return StormResult.processError(StormResult.Action.EXEC, usr, false,
          String.format(
            "%s Грузоотправитель и его адрес в плече с номером %s не равны Грузополучателю и его адресу в плече с номером %s.",
            msg, number + 1, number));
      }
    }

    // Не проверяем дочерние от разделенных заявок. Так как в дочерних заявках плечо хранения может быть 1-м.
    if (lo.getParentPrimaryDemand() == null) {
      boolean wrongStoring = entityManager
        .createQuery("select e from TransportationLogViewEntity e " +
          "join e.jobComponentLogistic.jobcomponent jc " +
          "join e.itemLogistic il " +
          "left join ItemLogisticEntity pil on pil.item = e.parentJobComponent.item " + //следующее плечо
          "left join pil.serviceType pst " +
          "left join JobComponentEntity chjc on chjc.parentJobComponent = jc " + //предыдущее плечо
          "left join TransportationLogViewEntity chv on chv.id = chjc.id " +
          "left join chv.itemLogistic chil " +
          "left join chil.serviceType chst " +
          "where e.bomLevel > 1 and e.logisticsorder.id = :pdId " +
          "  and e.jobComponentLogistic.extensionType = :type " +
          "  and il.serviceType.leverageType = :storing " +
          "  and (e.bomLevel = 2 " +
          "   or pst.leverageType <> :transport " +
          "   or chil is null or chst.leverageType <> :transport)", TransportationLogViewEntity.class)
        .setParameter("pdId", logisticsorderId)
        .setParameter("type", LEVERAGE)
        .setParameter("storing", STORING)
        .setParameter("transport", TRANSPORT)
        .getResultStream().findFirst().isPresent();
      if (wrongStoring) {
        String msg = "Не соблюдается правило: Плечо Хранение может быть только промежуточным между плечами с типом Транспортировка";
        return StormResult.processError(StormResult.Action.EXEC, usr, false, msg);
      }
    }

    if (TRUE.equals(lo.getDeliveryBySupplier())) {
      boolean isOk = entityManager
        .createQuery("select e.id from TransportationLogViewEntity e " +
          "join e.itemLogistic il " +
          "join e.jobComponentLogistic jcl " +
          "join ItemLogisticEntity pil on pil.item = e.parentJobComponent.item " + //следующее плечо
          "left join e.prevJobComponentLogistic prevjcl " +
          "where e.bomLevel > 1 and e.logisticsorder.id = :pdId " +
          "  and e.jobComponentLogistic.extensionType = :type " +
          "  and il.serviceType.leverageType = :transport " +
          "  and jcl.transportationType.selfdelivery = true" +
          "  and pil.serviceType.leverageType = :storing " +
          "  and prevjcl is null", Long.class)
        .setParameter("pdId", logisticsorderId)
        .setParameter("type", LEVERAGE)
        .setParameter("transport", TRANSPORT)
        .setParameter("storing", STORING)
        .getResultStream().findAny().isPresent();
      isOk = isOk || entityManager
        .createQuery("select e.id from TransportationLogViewEntity e " +
          "join e.itemLogistic il " +
          "join e.jobComponentLogistic jcl " +
          "join ItemLogisticEntity pil on pil.item = e.parentJobComponent.item " + //следующее плечо
          "join e.prevJobComponentLogistic.jcLogView prevjcl " + //предыдущее плечо
          "join prevjcl.itemLogistic previl " +
          "left join prevjcl.prevJobComponentLogistic fisrtjcl " + //предпредыдущее (первое) плечо
          "where e.bomLevel > 1 and e.logisticsorder.id = :pdId " +
          "  and e.jobComponentLogistic.extensionType = :type " +
          "  and il.serviceType.leverageType = :transport " +
          "  and jcl.transportationType.selfdelivery = true" +
          "  and pil.serviceType.leverageType = :storing " +
          "  and previl.serviceType.code = :stCode " +
          "  and fisrtjcl is null", Long.class)
        .setParameter("pdId", logisticsorderId)
        .setParameter("type", LEVERAGE)
        .setParameter("transport", TRANSPORT)
        .setParameter("storing", STORING)
        .setParameter("stCode", ServiceTypeEntity.Codes.INSURANCE)
        .getResultStream().findAny().isPresent();
      if (!isOk) {
        return StormResult.processError(StormResult.Action.EXEC, usr, false,
          "Первое плечо маршрута должно иметь тип услуги Транспортировка м/н или Транспортировка РФ, " +
            "и вид транспорта этого плеча должен быть со значением атрибута Самовывоз = Да.\n" +
            "Второе плечо маршрута должно иметь тип услуги Хранение.\n" +
            "Либо\n" +
            "Первое плечо маршрута должно иметь тип услуги Страхование.\n" +
            "Второе плечо маршрута должно иметь тип услуги Транспортировка м/н или Транспортировка РФ, " +
            "и вид транспорта этого плеча должен быть со значением атрибута Самовывоз = Да.\n" +
            "Третье плечо маршрута должно иметь тип услуги Хранение."
        );
      }
    }

    if (TRUE.equals(lo.getShipmentBySupplier())) {
      boolean isOk = entityManager
        .createQuery("select e.id from TransportationLogViewEntity e " +
          "join e.jobComponentLogistic.jobcomponent jc " +
          "join e.itemLogistic il " +
          "join e.jobComponentLogistic jcl " +
          "join JobComponentEntity chjc on chjc.parentJobComponent = jc " + //предыдущее плечо
          "join TransportationLogViewEntity chv on chv.id = chjc.id " +
          "join chv.itemLogistic chil " +
          "where e.bomLevel = 2 and e.logisticsorder.id = :pdId " +
          "  and e.jobComponentLogistic.extensionType = :type " +
          "  and il.serviceType.leverageType = :transport " +
          "  and jcl.transportationType.selfdelivery = true " +
          "  and chil.serviceType.leverageType = :storing", Long.class)
        .setParameter("pdId", logisticsorderId)
        .setParameter("type", LEVERAGE)
        .setParameter("transport", TRANSPORT)
        .setParameter("storing", STORING)
        .getResultStream().findAny().isPresent();
      if (!isOk) {
        return StormResult.processError(StormResult.Action.EXEC, usr, false,
          "Последнее плечо маршрута должно иметь тип услуги Транспортировка м/н или Транспортировка РФ, " +
            "и вид транспорта этого плеча должен быть со значением атрибута Самовывоз = Да. " +
            "Предпоследнее плечо маршрута должно иметь тип услуги Хранение."
        );
      }
    }

    // Проверка плеч дочерних заявок при дроблении Транспортировки после хранения
    if (lo.getParentPrimaryDemand() != null && lo.getParentPrimaryDemand().getJcLogViews() != null) {
      // Плечи исходной заявки, которые перешли в дочерние + предыдущее плечо Хранения
      List<JobComponentLogisticViewEntity> parentJclViews = lo.getParentPrimaryDemand().getJcLogViews().stream()
        .filter(v
          -> v.getBomLevel() != null && v.getBomLevel() > 1
          && LEVERAGE.equals(v.getJobComponentLogistic().getExtensionType())
          && (v.getStatus() != null && v.getStatus().getIsStopped()
          || STORING.equals(v.getLeverageType()) && v.getNextStatus() != null && v.getNextStatus().getIsStopped()))
        .sorted(Comparator.comparing(v -> ((JobComponentLogisticViewEntity) v).getBomLevel()).reversed())
        .collect(Collectors.toList());
      if (!parentJclViews.isEmpty()) {
        JobComponentLogisticViewEntity pjclv0 = parentJclViews.get(0);
        ServiceType.LEVERAGE_TYPE parentLeverageType = pjclv0.getLeverageType();
        if (STORING.equals(parentLeverageType)) {
          if (parentJclViews.size() < 2 || pjclv0.getStatus() == null || pjclv0.getStatus().getIsStopped()) {
            return StormResult.processError(StormResult.Action.EXEC, usr, false,
              "Исходная заявка неправильно разделена."
            );
          }
          if (jclViews.size() < 2) {
            return StormResult.processError(StormResult.Action.EXEC, usr, false,
              "В заявке первыми по маршруту должны быть плечи Хранение и Транспортировка."
            );
          }
          JobComponentLogisticViewEntity jclv0 = jclViews.get(0);
          ItemLogisticEntity il = jclv0.getItemLogistic();
          ItemLogisticEntity pil = pjclv0.getItemLogistic();
          JobComponentLogisticEntity jcl = jclv0.getJobComponentLogistic();
          JobComponentLogisticEntity pjcl = pjclv0.getJobComponentLogistic();
          ServiceType.LEVERAGE_TYPE leverageType = jclv0.getLeverageType();
          if (!Objects.equals(leverageType, parentLeverageType) ||
            !Objects.equals(il.getShipper(), pil.getShipper()) ||
            !Objects.equals(il.getShipperAddress(), pil.getShipperAddress()) ||
            !Objects.equals(il.getReceiver(), pil.getReceiver()) ||
            !Objects.equals(il.getReceiverAddress(), pil.getReceiverAddress()) ||
            !Objects.equals(jcl.getStockNode(), pjcl.getStockNode())) {
            return StormResult.processError(StormResult.Action.EXEC, usr, false,
              "Первое плечо должно быть Хранение и совпадать с соответствующим плечом родительской заявки."
            );
          }
          leverageType = jclViews.get(1).getLeverageType();
          parentLeverageType = parentJclViews.get(1).getLeverageType();
          if (!Objects.equals(leverageType, parentLeverageType)) {
            return StormResult.processError(StormResult.Action.EXEC, usr, false,
              "Второе плечо должно быть Транспортировка."
            );
          }
        }
      }
    }

    return StormResult.emptySuccess();
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void createStandardRoute(String name, Long logisticsorderId, UserBase usr) {
    if (StringUtils.isBlank(name)) {
      throw new ApplicationException("Не заполнено наименование маршрута.");
    }
    LogisticsOrder logisticsOrder = null;
    if (ScmoTools.isNotEmptyId(logisticsorderId)) {
      logisticsOrder = StormEntity.findByID(LogisticsOrder.class, logisticsorderId);
    }
    if (logisticsOrder == null) {
      throw new ApplicationException("Не найдена логистическая заявка.");
    }
    boolean hasJobLeverages = entityManager
      .createQuery("select e.id from JobComponentLogisticEntity e " +
        "where e.jobcomponent.primarydemand.id = :pdId " +
        "  and e.extensionType = :type", Long.class)
      .setParameter("pdId", logisticsorderId)
      .setParameter("type", LEVERAGE)
      .getResultStream().findAny().isPresent();
    if (!hasJobLeverages) {
      throw new ApplicationException("В заявке отсутствуют плечи.");
    }
    StormResult res = self.validateRoute(logisticsorderId, usr);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }

    // Эталонный маршрут
    RouteRevisionLog routeRevision = new RouteRevisionLog();
    routeRevision.name = name;
    routeRevision.externalCols.put("logisticOrderType_id", logisticsOrder.logisticsorder_type_id);
    routeRevision.externalCols.put("viewLeverage_shippingArea_id", logisticsOrder.shippingArea_id);
    routeRevision.externalCols.put("viewLeverage_deliveryArea_id", logisticsOrder.deliveryArea_id);
    routeRevision.routerevision_version = 0L;
    routeRevision.copyFrom_id = StormEntity.EMPTY_ID; //костыль! иначе при создании будет копироваться ТСИ последней ревизии
    routeRevision.copyBOM = false;
    routeRevision.copyOperations = false;
    res = routeRevision.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }
    // При создании плеча ищется эталонный маршрут (ЭМ).
    // А т.к. Зоны в ЭМ определяются из представления, то для получения их значений в Storm модели, необходимо сбросить кэши.
    StormCache.remove(routeRevision);
    RouteRevisionLogisticEntity rrl = entityManager
      .createQuery("select e from RouteRevisionLogisticEntity e where e.revision.id = :id", RouteRevisionLogisticEntity.class)
      .setParameter("id", routeRevision.id)
      .getResultStream().findAny().orElse(null);
    if (rrl != null) {
      RouteRevisionLeverageViewEntity rrlView = entityManager.find(RouteRevisionLeverageViewEntity.class, rrl.getId());
      if (rrlView != null) {
        entityManager.refresh(rrlView);
      }
      entityManager.refresh(rrl);
    }

    // Плечи эталонного маршрута
    List<JobLeverage> jobLeverages = StormEntity.asList(JobLeverage.class, usr, "index",
      new Search()
        .eqUnquoted("primarydemand_id", logisticsorderId)
        .gt("bom_level", "1"));
    int lastIdx = jobLeverages.size() - 1;
    for (int i = 0; i < jobLeverages.size(); i++) {
      JobLeverage jobLeverage = jobLeverages.get(i);
      LogisticLeverage logisticLeverage = new LogisticLeverage();
      logisticLeverage.top_revision_id = routeRevision.id;
      logisticLeverage.serviceType_id = jobLeverage.serviceType_id;
      logisticLeverage.shipper_id = i > 0 ? jobLeverage.shipper_id : null;
      logisticLeverage.shipperAddress_id = i > 0 ? jobLeverage.shipperAddress_id : null;
      logisticLeverage.receiver_id = i < lastIdx ? jobLeverage.receiver_id : null;
      logisticLeverage.receiverAddress_id = i < lastIdx ? jobLeverage.receiverAddress_id : null;
      logisticLeverage.transportationType_id = jobLeverage.transportationType_id;
      logisticLeverage.contractor_id = jobLeverage.contractor_id;
      logisticLeverage.contract_id = jobLeverage.contract_id;
      logisticLeverage.foreman_id = jobLeverage.foreman_id;
      logisticLeverage.production_time_edit = jobLeverage.production_time_edit;
      logisticLeverage.stockNode_id = jobLeverage.stockNode_id;
      res = logisticLeverage.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    StormCache.remove(routeRevision);
    routeRevision = StormEntity.findByID(RouteRevisionLog.class, routeRevision.id);
    assert routeRevision != null;
    routeRevision.status_id = stService.getApprovedStatusId(StatusAllowed.ENTITY_NAME_ROUTEREVISIONLOG, usr);
    // Костыль: поля ниже нужны для валидации, берутся из viewLeverage и поэтому до закрытия транзакции при перечитывании записи не подтянутся
    routeRevision.externalCols.put("viewLeverage_shippingArea_id", logisticsOrder.shippingArea_id);
    routeRevision.externalCols.put("viewLeverage_deliveryArea_id", logisticsOrder.deliveryArea_id);
    res = routeRevision.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }

    self.updateRouteRevision(logisticsorderId, routeRevision.id, usr);
    usr.createMessage(UserMessageLevel.INFO, String.format("Создан эталонный маршрут %s", routeRevision.presentAsSingleString()));
  }

	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public Long getWorkflowStepId(Long logisticsorderId, String workflowStepName) {
		Long ret = null;
		if (ScmoTools.isEmptyId(logisticsorderId) || StringUtils.isBlank(workflowStepName)) {
			return ret;
		}
		LogisticsOrderEntity enLogisticsOrder = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
		if (enLogisticsOrder == null) {
			return ret;
		}
		WorkflowStepEntity enWorkflowStep = enLogisticsOrder.getWorkflowStep();
		if (enWorkflowStep == null) {
			return ret;
		}
		AbstractWorkflowEntity enWorkflow = enWorkflowStep.getWorkflow();
		if (enWorkflow == null) {
			return ret;
		}
		List<WorkflowStepEntity> listWorkflowStepEntity = enWorkflow.getSteps();
		if (listWorkflowStepEntity == null || listWorkflowStepEntity.isEmpty()) {
			return ret;
		}
		WorkflowStepEntity enWorkflowStepEntity = listWorkflowStepEntity.stream().filter((e) -> e.getName() != null && e.getName().equals(workflowStepName)).findAny().orElse(null);
		if (enWorkflowStepEntity == null) {
			String msg = String.format("Шаг \"%s\" не найден в рабочем процессе \"%s\".", workflowStepName, enWorkflow.getName());
			log.warn(msg);
			return ret;
		}
		ret = enWorkflowStepEntity.getId();
		return ret;
	}

	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public Long getWorkflowStepId(Long logisticsorderId, Long toStatusId) {
    return getWorkflowStepId(logisticsorderId, toStatusId, entityManager, false);
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public Long getLastWorkflowStepId(Long logisticsorderId, Long toStatusId) {
    return getWorkflowStepId(logisticsorderId, toStatusId, entityManager, true);
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public Long getVisitedWorkflowStepId(Long logisticsorderId, Long toStatusId) {
    if (ScmoTools.isEmptyId(logisticsorderId) || ScmoTools.isEmptyId(toStatusId)) {
      return null;
    }
    // От последнего перехода к первому: сначала шаг, на который пришли, затем с которого ушли; текущий шаг не берем
    List<Long> res = entityManager
      .createQuery("select case when ts.id = :status and t.id <> cs.id then t.id else f.id end " +
        "from LogisticsOrderEntity o " +
        "join o.workflowStep cs, " +
        "WFStepRouteEntity e " +
        "join e.stepLink l " +
        "join l.toStep t " +
        "left join t.changeStatusTo ts " +
        "join l.fromStep f " +
        "left join f.changeStatusTo fs " +
        "where o.id = :id and e.objectId = o.id " +
        "and (ts.id = :status and t.id <> cs.id " +
        "  or fs.id = :status and f.id <> cs.id) " +
        "order by e.id desc", Long.class)
      .setParameter("id", logisticsorderId)
      .setParameter("status", toStatusId)
      .setMaxResults(1)
      .getResultList();
    return res.isEmpty() ? null : res.get(0);
  }

  /**
   * Получение ID шага рабочего процесса по ID статуса, который будет установлен
   *
   * @param logisticsorderId ID логистической заявки
   * @param toStatusId       ID устаналиваемого статуса
   * @param getLast          <b>TRUE</b> - последний по orderNum шаг; <b>FALSE</b> - первый по orderNum шаг
   * @return ID шаг рарабочего процесса
   */
  private Long getWorkflowStepId(Long logisticsorderId, Long toStatusId, EntityManager em, boolean getLast) {
    Long ret = null;
    if (ScmoTools.isEmptyId(logisticsorderId) || ScmoTools.isEmptyId(toStatusId)) {
      return ret;
    }
    LogisticsOrderEntity enLogisticsOrder = em.find(LogisticsOrderEntity.class, logisticsorderId);
    if (enLogisticsOrder == null) {
      return ret;
    }
    WorkflowStepEntity enWorkflowStep = enLogisticsOrder.getWorkflowStep();
    if (enWorkflowStep == null) {
      return ret;
    }
    AbstractWorkflowEntity enWorkflow = enWorkflowStep.getWorkflow();
    if (enWorkflow == null) {
      return ret;
    }
    List<WorkflowStepEntity> listWorkflowStepEntity = enWorkflow.getSteps();
    if (listWorkflowStepEntity == null || listWorkflowStepEntity.isEmpty()) {
      return ret;
    }
    if (getLast) {
      Collections.reverse(listWorkflowStepEntity);
    }
    WorkflowStepEntity enWorkflowStepEntity = listWorkflowStepEntity.stream()
      .filter((e) -> e.getChangeStatusTo() != null && Objects.equals(e.getChangeStatusTo().getId(), toStatusId))
      .findFirst().orElse(null);
    if (enWorkflowStepEntity == null) {
      StatusEntity enStatus = em.find(StatusEntity.class, toStatusId);
      String msg = String.format("Шаг с переходом на статус \"%s\" не найден в рабочем процессе \"%s\".", enStatus.getName(), enWorkflow.getName());
      log.warn(msg);
      return ret;
    }
    ret = enWorkflowStepEntity.getId();
    return ret;
  }

  @Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public Map<Long, List<Long>> getMapJobLeverageIdsByLeverageDocumentId(Long leverageDocumentId) {
		Map<Long,List<Long>> ret = new HashMap<Long, List<Long>>();
		if (ScmoTools.isEmptyId(leverageDocumentId)) {
			return ret;
		}
		List<Long> listLogisticsOrderIds = getListLogisticsOrderIdsByLeverageDocumentId(leverageDocumentId);
		if (listLogisticsOrderIds.isEmpty()) {
			return ret;
		}
		// Мапа плеч по заявкам
		ret = entityManager
				.createQuery(""
						+ "select"
							+ " e.jobcomponent.primarydemand.id, e.id"
						+ " from JobComponentLogisticEntity e"
						+ " where e.jobcomponent.primarydemand.id in (:pListIds)"
							+ " and e.jobcomponent.bomLevel > 1"
							+ " and e.extensionType = :pExtensionType"
							, Object[].class)
				.setParameter("pListIds", listLogisticsOrderIds)
				.setParameter("pExtensionType", LEVERAGE)
				.getResultStream()
				.collect(Collectors.groupingBy(
						(o) -> (Long) o[0],
						Collectors.mapping((o) -> (Long) o[1], Collectors.toList())
						))
				;
		return ret;
	}

	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getListLogisticsOrderIdsByLeverageDocumentId(Long leverageDocumentId) {
		List<Long> ret = new ArrayList<Long>();
		if (ScmoTools.isEmptyId(leverageDocumentId)) {
			return ret;
		}
		ret = entityManager
				.createQuery("select distinct jc.primarydemand.id from LeverageDocumentLineEntity e " +
          "join e.jobComponentLogistic jcl " +
          "join jcl.jobcomponent jc " +
          "where e.document.id = :docId", Long.class)
				.setParameter("docId", leverageDocumentId)
				.getResultList()
				;
		return ret;
	}

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void changeWorkflowStepByLeveragesStatus(Long logisticsorderId) {
    if (logisticsorderId == null) {
      return;
    }
    LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    if (lo != null && lo.getStatus() != null && (lo.getStatus().getIsApproving() || lo.getStatus().getIsProcessing())) {
      Locale locale = HttpRequestHelper.getCurrentLocale();
      boolean toApproving = entityManager
        .createQuery("select e.id from JobStepEntity e " +
          "join e.status s " +
          "join e.jobcomponent jc " +
          "join JobComponentLogisticEntity jcl on jcl.jobcomponent = jc " +
          "where jc.bomLevel > 1 and jc.primarydemand.id = :pdId " +
          "  and true not in (s.isApproved, s.isProcessing, s.isCompleted, s.isStopped) " +
          "  and jcl.extensionType = :extType", Long.class)
        .setParameter("pdId", logisticsorderId)
        .setParameter("extType", LEVERAGE)
        .getResultStream().findAny().isPresent();
      if (toApproving && lo.getStatus().getIsProcessing()) {
        Long wfStepId = getWfStepId(logisticsorderId, Status.APPROVING, false);
        appContext.publishEvent(new TransactionAfterCommitEvent(() ->
          wfService.changeStep(LogisticsOrderEntity.class, logisticsorderId, wfStepId, null, null, false, locale)
        ));
      }
      if (!toApproving && lo.getStatus().getIsApproving()) {
        Long wfStepId = getWfStepId(logisticsorderId, Status.PROCESSING, false);
        appContext.publishEvent(new TransactionAfterCommitEvent(() ->
          wfService.changeStep(LogisticsOrderEntity.class, logisticsorderId, wfStepId, null, null, false, locale)
        ));
      }
    }
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public List<Long> getOrderMembersByBundle(Long bundleId, List<Long> logisticsOrderIds) {
    Set<Long> res = new HashSet<>();

    if (ScmoTools.isNotEmptyId(bundleId)) {
      BundleEntity bundle = entityManager.find(BundleEntity.class, bundleId);
      if (bundle != null) {
        List<Long> listLogisticsOrderIds = bundle.getLogisticsOrders().stream()
          .map(EntityBase::getId)
          .filter(id -> logisticsOrderIds == null || logisticsOrderIds.isEmpty() || logisticsOrderIds.contains(id))
          .collect(Collectors.toList());
        if (!listLogisticsOrderIds.isEmpty()) {
          for (Long logisticsOrderId : listLogisticsOrderIds) {
            List<Long> listIds = getOrderMembers(logisticsOrderId);
            if (listIds != null && !listIds.isEmpty()) {
              res.addAll(listIds);
            }
          }
        }
      }
    }

    return new ArrayList<>(res);
  }

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderMembersByLeverageDocument(Long leverageDocumentId) {
		Set<Long> res = new HashSet<>();

		if (ScmoTools.isNotEmptyId(leverageDocumentId)) {
			List<Long> listLogisticsOrderIds = getListLogisticsOrderIdsByLeverageDocumentId(leverageDocumentId);
			if (!listLogisticsOrderIds.isEmpty()) {
				for (Long logisticsOrderId : listLogisticsOrderIds) {
					List<Long> listIds = getOrderMembers(logisticsOrderId);
					if (listIds != null && !listIds.isEmpty()) {
						res.addAll(listIds);
					}
				}
			}
		}

		return new ArrayList<>(res);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderMembersByLeverageLog(Long leverageLogId) {
		Set<Long> res = new HashSet<>();

		TransportationLogViewEntity log = JPAHelper.getReference(TransportationLogViewEntity.class, leverageLogId, entityManager);
		if (log != null && log.getLogisticsorder() != null) {
			List<Long> listIds = getOrderMembers(log.getLogisticsorder().getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderMembers(Long logisticsorderId) {
		Set<Long> res = new HashSet<>();

		if (logisticsorderId != null) {
			res.addAll(getOrderCustomer(logisticsorderId));
			res.addAll(getOrderExecutors(logisticsorderId));
			res.addAll(getOrderPlanner(logisticsorderId));
			res.addAll(getOrderLeader(logisticsorderId));
			res.addAll(getOrderController(logisticsorderId));
		}
		return new ArrayList<>(res);
	}

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public List<Long> getOrderCustomersByBundle(Long bundleId, List<Long> logisticsOrderIds) {
    Set<Long> res = new HashSet<>();
    if (ScmoTools.isNotEmptyId(bundleId)) {
      BundleEntity bundle = entityManager.find(BundleEntity.class, bundleId);
      if (bundle != null) {
        List<Long> listLogisticsOrderIds = bundle.getLogisticsOrders().stream()
          .map(EntityBase::getId)
          .filter(id -> logisticsOrderIds == null || logisticsOrderIds.isEmpty() || logisticsOrderIds.contains(id))
          .collect(Collectors.toList());
        if (!listLogisticsOrderIds.isEmpty()) {
          for (Long logisticsOrderId : listLogisticsOrderIds) {
            List<Long> listIds = getOrderCustomer(logisticsOrderId);
            if (listIds != null && !listIds.isEmpty()) {
              res.addAll(listIds);
            }
          }
        }
      }
    }
    return new ArrayList<>(res);
  }

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderCustomersByLeverageDocument(Long leverageDocumentId) {
		Set<Long> res = new HashSet<>();
		if (ScmoTools.isNotEmptyId(leverageDocumentId)) {
			List<Long> listLogisticsOrderIds = getListLogisticsOrderIdsByLeverageDocumentId(leverageDocumentId);
			if (!listLogisticsOrderIds.isEmpty()) {
				for (Long logisticsOrderId : listLogisticsOrderIds) {
					List<Long> listIds = getOrderCustomer(logisticsOrderId);
					if (listIds != null && !listIds.isEmpty()) {
						res.addAll(listIds);
					}
				}
			}
		}
		return new ArrayList<>(res);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderCustomerByLeverageLog(Long leverageLogId) {
		Set<Long> res = new HashSet<>();

		TransportationLogViewEntity log = JPAHelper.getReference(TransportationLogViewEntity.class, leverageLogId, entityManager);
		if (log != null && log.getLogisticsorder() != null) {
			List<Long> listIds = getOrderCustomer(log.getLogisticsorder().getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderCustomer(Long logisticsorderId) {
		Set<Long> res = new HashSet<>();

		LogisticsOrderEntity o = JPAHelper.getReference(LogisticsOrderEntity.class, logisticsorderId, entityManager);
		if (o!=null) {
			if (o.getCustomerContact()!=null) {
				Long usrId = employeeService.getUserByEmployee(o.getCustomerContact().getId());
				if (usrId!=null) {
					res.add(usrId);
				}
			}
		}

		return new ArrayList<>(res);
	}

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public List<Long> getOrderExecutorsByBundle(Long bundleId, List<Long> logisticsOrderIds) {
    Set<Long> res = new HashSet<>();
    if (ScmoTools.isNotEmptyId(bundleId)) {
      BundleEntity bundle = entityManager.find(BundleEntity.class, bundleId);
      if (bundle != null) {
        List<Long> listLogisticsOrderIds = bundle.getLogisticsOrders().stream()
          .map(EntityBase::getId)
          .filter(id -> logisticsOrderIds == null || logisticsOrderIds.isEmpty() || logisticsOrderIds.contains(id))
          .collect(Collectors.toList());
        if (!listLogisticsOrderIds.isEmpty()) {
          for (Long logisticsOrderId : listLogisticsOrderIds) {
            List<Long> listIds = getOrderExecutors(logisticsOrderId);
            if (listIds != null && !listIds.isEmpty()) {
              res.addAll(listIds);
            }
          }
        }
      }
    }
    return new ArrayList<>(res);
  }

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderExecutorsByLeverageDocument(Long leverageDocumentId) {
		Set<Long> res = new HashSet<>();
		if (ScmoTools.isNotEmptyId(leverageDocumentId)) {
			List<Long> listLogisticsOrderIds = getListLogisticsOrderIdsByLeverageDocumentId(leverageDocumentId);
			if (!listLogisticsOrderIds.isEmpty()) {
				for (Long logisticsOrderId : listLogisticsOrderIds) {
					List<Long> listIds = getOrderExecutors(logisticsOrderId);
					if (listIds != null && !listIds.isEmpty()) {
						res.addAll(listIds);
					}
				}
			}
		}
		return new ArrayList<>(res);
	}

	@Override
	public List<Long> getOrderExecutorsByLeverageLog(Long leverageLogId) {
		Set<Long> res = new HashSet<>();

		TransportationLogViewEntity log = JPAHelper.getReference(TransportationLogViewEntity.class, leverageLogId, entityManager);
		if (log != null && log.getLogisticsorder() != null) {
			List<Long> listIds = getOrderExecutors(log.getLogisticsorder().getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderExecutors(Long logisticsorderId) {
		Set<Long> res = new HashSet<>();

		LogisticsOrderEntity o = JPAHelper.getReference(LogisticsOrderEntity.class, logisticsorderId, entityManager);
		if (o!=null) {

			List<Long> empIdList = new ArrayList<>(); //список id сотрудников

			if (o.getPlannerContact()!=null) {
				empIdList.add(o.getPlannerContact().getId());  //плановик
			}

			//Ответственные по плечам
			List<Long> leverageEmpIds = entityManager.createQuery("select distinct jlc.foreman.id from JobComponentLogisticEntity jlc join jlc.jobcomponent jc"
					+ " where jc.primarydemand.id = :id and jlc.foreman is not null", Long.class)
					.setParameter("id", o.getId())
					.getResultList();
			if (leverageEmpIds.size()>0) {
				empIdList.addAll(leverageEmpIds);
			}

			if (empIdList.size()>0) {
        Map<Long, UserEntity> userByEmployeeMap = employeeService.getUserByEmployeeMap(empIdList, entityManager);
				res.addAll(userByEmployeeMap.values().stream().map(EntityBase::getId).collect(Collectors.toSet()));
			}
		}

		return new ArrayList<>(res);
	}

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public List<Long> getOrderPlannersByBundle(Long bundleId, List<Long> logisticsOrderIds) {
    Set<Long> res = new HashSet<>();
    if (ScmoTools.isNotEmptyId(bundleId)) {
      BundleEntity bundle = entityManager.find(BundleEntity.class, bundleId);
      if (bundle != null) {
        List<Long> listLogisticsOrderIds = bundle.getLogisticsOrders().stream()
          .map(EntityBase::getId)
          .filter(id -> logisticsOrderIds == null || logisticsOrderIds.isEmpty() || logisticsOrderIds.contains(id))
          .collect(Collectors.toList());
        if (!listLogisticsOrderIds.isEmpty()) {
          for (Long logisticsOrderId : listLogisticsOrderIds) {
            List<Long> listIds = getOrderPlanner(logisticsOrderId);
            if (listIds != null && !listIds.isEmpty()) {
              res.addAll(listIds);
            }
          }
        }
      }
    }
    return new ArrayList<>(res);
  }

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderPlannersByLeverageDocument(Long leverageDocumentId) {
		Set<Long> res = new HashSet<>();
		if (ScmoTools.isNotEmptyId(leverageDocumentId)) {
			List<Long> listLogisticsOrderIds = getListLogisticsOrderIdsByLeverageDocumentId(leverageDocumentId);
			if (!listLogisticsOrderIds.isEmpty()) {
				for (Long logisticsOrderId : listLogisticsOrderIds) {
					List<Long> listIds = getOrderPlanner(logisticsOrderId);
					if (listIds != null && !listIds.isEmpty()) {
						res.addAll(listIds);
					}
				}
			}
		}
		return new ArrayList<>(res);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderPlannerByLeverageLog(Long leverageLogId) {
		Set<Long> res = new HashSet<>();

		TransportationLogViewEntity log = JPAHelper.getReference(TransportationLogViewEntity.class, leverageLogId, entityManager);
		if (log != null && log.getLogisticsorder() != null) {
			List<Long> listIds = getOrderPlanner(log.getLogisticsorder().getId());
			if (listIds != null && !listIds.isEmpty()) {
				res.addAll(listIds);
			}
		}

		return new ArrayList<>(res);
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<Long> getOrderPlanner(Long logisticsorderId) {
		Set<Long> res = new HashSet<>();

		LogisticsOrderEntity o = JPAHelper.getReference(LogisticsOrderEntity.class, logisticsorderId, entityManager);
		if (o!=null) {
			if (o.getPlannerContact()!=null) {
				Long usrId = employeeService.getUserByEmployee(o.getPlannerContact().getId());
				if (usrId!=null) {
					res.add(usrId);
				}
			}
		}

		return new ArrayList<>(res);
	}

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public List<Long> getOrderLeader(Long logisticsorderId) {
    List<Long> res = new ArrayList<>();

    LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    if (lo != null && lo.getLeader() != null) {
      res.add(lo.getLeader().getId());
    }

    return res;
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public List<Long> getOrderController(Long logisticsorderId) {
    List<Long> res = new ArrayList<>();

    LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    if (lo != null && lo.getEconomist() != null) {
      res.add(lo.getEconomist().getId());
    }

    return res;
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public List<Long> getCustomerLeaders(Long logisticsorderId) {
    return getCustomerGroupsMembers(logisticsorderId, User2GroupEntity::isLeader);
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public List<Long> getCustomerControllers(Long logisticsorderId) {
    return getCustomerGroupsMembers(logisticsorderId, User2GroupEntity::isController);
  }

  private List<Long> getCustomerGroupsMembers(Long logisticsorderId, Predicate<User2GroupEntity> memberFilter) {
    List<Long> res = new ArrayList<>();
    if (logisticsorderId == null) {
      return res;
    }
    LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    if (logisticsOrder == null) {
      return res;
    }
    MetaEntity me = MetaEntity.getForEntityClass(LogisticsOrder.class);
    if (me == null) {
      return res;
    }
    List<Long> orderCustomerIds = self.getOrderCustomer(logisticsorderId);
    if (orderCustomerIds.isEmpty()) {
      return res;
    }
    UserEntity user = entityManager.find(UserEntity.class, orderCustomerIds.get(0));
    if (user == null) {
      return res;
    }
    List<User2GroupEntity> user2GroupList = user.getUser2GroupList();
    if (CollectionUtils.isEmpty(user2GroupList)) {
      return res;
    }
    res = user2GroupList.stream()
      .map(User2GroupEntity::getGroup).filter(Objects::nonNull)
      .filter(g -> g.getMe() != null && me.id.equals(g.getMe().getId()))
      .map(UserGroupEntity::getMembers).filter(Objects::nonNull)
      .flatMap(Collection::stream)
      .filter(memberFilter)
      .map(ug -> ug.getUser().getId())
      .collect(Collectors.toList());

    return res;
  }

  /** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
	public List<UserGroupComplex> getUserGroups(List<ObjectUserGroup> beanGroupsDefinitions) {
		List<UserGroupComplex> lst = new ArrayList<>();
		if (beanGroupsDefinitions != null && !beanGroupsDefinitions.isEmpty()) {
			for (ObjectUserGroup grp:beanGroupsDefinitions) {
				UserGroupComplex rec = new UserGroupComplex();
				String code = grp.getCode();
				rec.id = new Integer(code.hashCode()).longValue();
				rec.isGroup = true;
				rec.isBean = true;
				rec.code = code;
				rec.name = LangRU.get(code);
				rec.setUsersFunction(grp.getUsersFunction());
				rec.setUsersBiFunction(grp.getUsersBiFunction());
				lst.add(rec);
			}
		}
		return lst;
	}

	/** {@inheritDoc} */
	@Override
	@Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
	public void saveObjectMessageLink(ObjectMessage objectMessage, Set<LogisticsOrderEntity> setLogisticsOrderEntity) {
		if (setLogisticsOrderEntity == null || setLogisticsOrderEntity.isEmpty()) {
			return;
		}
		ObjectMessageEntity msg = entityManager.getReference(ObjectMessageEntity.class, objectMessage.getId());
		Long meId = MetaEntity.getForEntityClass(LogisticsOrder.class).getId();
		StormMetaEntity me = entityManager.getReference(StormMetaEntity.class, meId);
		for (LogisticsOrderEntity enLogisticsOrder : setLogisticsOrderEntity) {
			ObjectMessageLinkEntity link = new ObjectMessageLinkEntity();
			link.setMessage(msg);
			link.setMe(me);
			link.setObjectId(enLogisticsOrder.getId());
			entityManager.persist(link);
		}
	}

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public boolean needControllerReview(Long logisticsorderId) {
    if (logisticsorderId == null) {
      return false;
    }
    MetaEntity me = MetaEntity.getForEntityClass(LogisticsOrder.class);
    if (me == null) {
      return false;
    }
    List<Long> orderCustomers = self.getOrderCustomer(logisticsorderId);
    if (orderCustomers.isEmpty()) {
      return false;
    }
    boolean controllerCheck = entityManager
      .createQuery("select e.id from User2GroupEntity e " +
        "join e.group g " +
        "join g.members m " +
        "where e.user.id = :userId " +
        "  and g.me.id = :meId " +
        "  and m.controller = true", Long.class)
      .setParameter("userId", orderCustomers.get(0))
      .setParameter("meId", me.id)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    return controllerCheck;
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public boolean needLeaderReview(Long logisticsorderId) {
    if (logisticsorderId == null) {
      return false;
    }
    LogisticsOrderEntity logisticsOrder = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
    if (logisticsOrder == null) {
      return false;
    }
    MetaEntity me = MetaEntity.getForEntityClass(LogisticsOrder.class);
    if (me == null) {
      return false;
    }
    List<Long> orderCustomers = self.getOrderCustomer(logisticsorderId);
    if (orderCustomers.isEmpty()) {
      return false;
    }
    List<UserGroupEntity> groups = entityManager
      .createQuery("select g from User2GroupEntity e " +
        "join e.group g " +
        "join g.members m " +
        "where e.user.id = :userId " +
        "  and g.me.id = :meId " +
        "  and m.leader = true", UserGroupEntity.class)
      .setParameter("userId", orderCustomers.get(0))
      .setParameter("meId", me.id)
      .getResultList();
    boolean leaderCheck = false;
    if (!groups.isEmpty()) {
      leaderCheck = groups.stream().anyMatch(g -> TRUE.equals(g.isLeaderControl()));

      leaderCheck = leaderCheck || TRUE.equals(logisticsOrder.getShipmentAbroad());
      leaderCheck = leaderCheck || TRUE.equals(logisticsOrder.getCostReclaim());
      leaderCheck = leaderCheck || (logisticsOrder.getLogisticsOrderType() != null &&
        (EMERGENCY.equals(logisticsOrder.getLogisticsOrderType().getCode()) || URGENT.equals(logisticsOrder.getLogisticsOrderType().getCode())));

      LogisticDefaults defaults = LogisticDefaults.obtainRO();
      if (!leaderCheck && defaults != null) {
        if (logisticsOrder.getLogOrderPackageList() != null && !logisticsOrder.getLogOrderPackageList().isEmpty()) {
          BigDecimal maxLength = ScmoTools.coalesce(defaults.maxLength, BigDecimal.ZERO);
          BigDecimal maxWidth = ScmoTools.coalesce(defaults.maxWidth, BigDecimal.ZERO);
          BigDecimal maxHeight = ScmoTools.coalesce(defaults.maxHeight, BigDecimal.ZERO);
          BigDecimal maxWeight = ScmoTools.coalesce(defaults.maxWeight, BigDecimal.ZERO);

          for (LogisticsOrderPackagesEntity pck : logisticsOrder.getLogOrderPackageList()) {
            if (isExceedingLimit(pck.getDimLength(), maxLength) ||
              isExceedingLimit(pck.getDimWidth(), maxWidth) ||
              isExceedingLimit(pck.getDimHeight(), maxHeight) ||
              isExceedingLimit(pck.getGrossWeight(), maxWeight)) {
              leaderCheck = true;
              break;
            }
          }
        }

        if (!leaderCheck && ScmoTools.coalesce(defaults.maxCost, BigDecimal.ZERO).compareTo(BigDecimal.ZERO) > 0) {
          BigDecimal amount = BigDecimal.ZERO;
          if (CollectionUtils.isNotEmpty(logisticsOrder.getLogOrderInvoiceList())) {
            amount = logisticsOrder.getLogOrderInvoiceList().stream()
              .map(LogisticsOrderInvoiceEntity::getTotalAmountBasicCurrency).filter(Objects::nonNull)
              .reduce(BigDecimal.ZERO, BigDecimal::add);
          }
          leaderCheck = amount.compareTo(defaults.maxCost) > 0;
        }
      }
    }
    return leaderCheck;
  }

  private boolean isExceedingLimit(BigDecimal value, BigDecimal limit) {
    return limit.compareTo(BigDecimal.ZERO) > 0 && value != null && value.compareTo(limit) > 0;
  }

  private static <T extends EntityBase> Long getEntityId(T entity) {
    return entity != null ? entity.getId() : null;
  }

  private static final int COMPLETION_RETRY_MAX_ATTEMPTS = 30;
  private static final long COMPLETION_RETRY_DELAY_MS = 2000L;

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRES_NEW)
  public boolean tryCompleteOrObsoleteLogisticsOrder(Long logisticsOrderId) {
    LogisticsOrderEntity lo = JPAHelper.find(LogisticsOrderEntity.class, logisticsOrderId, entityManager);
    if (lo == null) {
      return true;
    }
    if (lo.getStatus() != null && (lo.getStatus().getIsCompleted() || lo.getStatus().getIsObsolete())) {
      return true;
    }

    List<JobComponentLogisticEntity> listJobLeverage = entityManager
        .createQuery("select e from JobComponentLogisticEntity e " +
          "where e.jobcomponent.primarydemand.id = :pdId " +
          "  and e.jobcomponent.bomLevel > 1 " +
          "  and e.extensionType = :extType", JobComponentLogisticEntity.class)
        .setParameter("pdId", logisticsOrderId)
        .setParameter("extType", LEVERAGE)
        .getResultList();
    if (listJobLeverage.isEmpty()) {
      return true;
    }

    List<StatusEntity> statuses = listJobLeverage.stream()
        .map(JobComponentLogisticEntity::getStatus).filter(Objects::nonNull)
        .collect(Collectors.toList());
    if (statuses.size() != listJobLeverage.size()) {
      return true;
    }

    Long targetStatusId = null;
    boolean allCompleted = statuses.stream().allMatch(StatusEntity::getIsCompleted);
    if (allCompleted) {
      targetStatusId = StormCache.findIDByStr(Status.class, Status.COMPLETED);
    } else {
      boolean allCompletedOrObsolete = statuses.stream().allMatch(s -> s.getIsCompleted() || s.getIsObsolete());
      boolean hasObsolete = allCompletedOrObsolete && statuses.stream().anyMatch(StatusEntity::getIsObsolete);
      if (hasObsolete) {
        targetStatusId = StormCache.findIDByStr(Status.class, Status.OBSOLETE);
      }
    }
    if (targetStatusId == null) {
      return true;
    }

    Long newStepId = self.getWorkflowStepId(logisticsOrderId, targetStatusId);
    if (newStepId == null) {
      StatusEntity enStatus = entityManager.find(StatusEntity.class, targetStatusId);
      String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", enStatus != null ? enStatus.getName() : targetStatusId);
      throw new ApplicationException(msg);
    }

    if (!primaryDemandService.lockPrimaryDemand(logisticsOrderId)) {
      return false;
    }
    appContext.publishEvent(new TransactionAfterCompleteEvent(() -> primaryDemandService.unlockPrimaryDemand(logisticsOrderId)));

    Locale locale = HttpRequestHelper.getCurrentLocale();
    wfService.changeStep(LogisticsOrderEntity.class, logisticsOrderId, newStepId, null, null, false, locale);
    return true;
  }

  @Override
  public void completeOrObsoleteLogisticsOrderWithRetry(Long logisticsOrderId) {
    if (logisticsOrderId == null) {
      return;
    }
    boolean finished = self.tryCompleteOrObsoleteLogisticsOrder(logisticsOrderId);
    if (finished) {
      return;
    }
    log.debug("Логистическая заявка {} заблокирована при попытке автоматического завершения. Запуск фоновых повторных попыток...", logisticsOrderId);

    SecurityContext securityContext = SecurityContextHolder.getContext();
    CompletableFuture.runAsync(() -> {
      if (securityContext != null) {
        SecurityContextHolder.setContext(securityContext);
      }
      try {
        for (int attempt = 1; attempt <= COMPLETION_RETRY_MAX_ATTEMPTS; attempt++) {
          try {
            Thread.sleep(COMPLETION_RETRY_DELAY_MS);
          } catch (InterruptedException ie) {
            log.warn("Повторные попытки завершения логистической заявки {} прерваны", logisticsOrderId);
            return;
          }
          boolean done = self.tryCompleteOrObsoleteLogisticsOrder(logisticsOrderId);
          if (done) {
            log.debug("Логистическая заявка {} успешно обработана в фоновом режиме на попытке {}", logisticsOrderId, attempt);
            return;
          }
          log.debug("Логистическая заявка {} заблокирована (попытка {}/{})...", logisticsOrderId, attempt, COMPLETION_RETRY_MAX_ATTEMPTS);
        }
        log.error("Не удалось завершить логистическую заявку {} после {} попыток из-за блокировки", logisticsOrderId, COMPLETION_RETRY_MAX_ATTEMPTS);
      } catch (Exception ex) {
        log.error(ex.getLocalizedMessage(), ex);
      } finally {
        SecurityContextHolder.clearContext();
      }
    });
  }

}
