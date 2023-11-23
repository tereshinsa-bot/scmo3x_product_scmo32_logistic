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

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.scmo.base.StormEntityHelper;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderEntity;
import ru.rightstep.logistic.domain.entity.pdm.RouteRevisionLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrder.INSURANCE;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.logistic.models.scmo_pdm.LogisticLeverage;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.ManufacturingUnitEntity;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.domain.entity.mlm.ResourceGroupEntity;
import ru.rightstep.scmo.domain.entity.pdm.ComponentEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteRevisionEntity;
import ru.rightstep.scmo.domain.entity.pdm.StepTypeEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_jm.JobOrderVisible;
import ru.rightstep.scmo.models.scmo_jm.StatusAllowedJobStep;
import ru.rightstep.scmo.models.scmo_jm.service.JobComponentService;
import ru.rightstep.scmo.models.scmo_mdm.StatusTransition;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_mlm.ResourceType;
import ru.rightstep.scmo.models.scmo_mlm.Site;
import ru.rightstep.scmo.models.scmo_mlm.service.JobCalendarService;
import ru.rightstep.scmo.models.scmo_pdm.Component;
import ru.rightstep.scmo.models.scmo_pdm.RouteRevision;
import ru.rightstep.scmo.models.scmo_pdm.Step;
import ru.rightstep.scmo.models.scmo_sys.SCMOLog;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static ru.rightstep.scmo.models.scmo_pln.service.IJobBomBuilder.SECONDS_IN_HOUR;

@Service(LogisticsOrderService.NAME)
public class LogisticsOrderServiceImpl extends ServiceCommon implements LogisticsOrderService {

  @Autowired
  private IDataSource dataSource;

  @Autowired
  private JobComponentService jobComponentService;

  @Autowired
  private StatusTransitionService stService;

  @Autowired
  private JobCalendarService jobCalendarService;


  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void updateRouteRevision(Long logisticsorderId, Long routerevisionId, UserBase usr) {
    if (ScmoTools.isEmptyId(logisticsorderId)) {
      return;
    }
    LogisticsOrder logisticsOrder = StormEntity.findByID(LogisticsOrder.class, logisticsorderId);
    if (logisticsOrder == null) {
      return;
    }
    logisticsOrder.routerevision_id = routerevisionId;
    StormResult res = logisticsOrder.save(usr, true, true, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getMessage());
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
    if (!hasCost && !INSURANCE.NOT.name().equals(logisticsOrder.insurance)) {
      logisticsOrder.insurance = INSURANCE.NOT.name();
      StormResult res = logisticsOrder.save(usr, true, true, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getMessage());
      }
    }
  }

  //TODO перенести метод в JobComponentLogisticService
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void deleteJobComponents(Long logisticsorderId) throws Exception {
    if (ScmoTools.isEmptyId(logisticsorderId)) {
      return;
    }
    List<Long> jcExtIds = entityManager
      .createQuery("select e.id from JobComponentLogisticEntity e " +
        "where e.jobcomponent.primarydemand.id = :pdId", Long.class)
      .setParameter("pdId", logisticsorderId)
      .getResultList();
    if (!jcExtIds.isEmpty()) {
      entityManager
        .createQuery("delete from JobComponentLogisticEntity e where e.id in (:ids)")
        .setParameter("ids", jcExtIds)
        .executeUpdate();
    }
    jobComponentService.deleteByPD(logisticsorderId); //удалить ПСИ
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

    JobComponentEntity jc = entityManager
      .createQuery("select e from JobComponentEntity e " +
        "where e.primarydemand.id = :pdId and e.bomLevel = 1", JobComponentEntity.class)
      .setParameter("pdId", logisticsorderId)
      .getResultStream().findAny().orElse(null);
    if (jc == null) {
      res = StormResult.processError(usr, true, JobOrderVisible.ERR_CANT_CREATE_BOM, "Не найден JobComponent первого уровня.", lo.getStormSingleString());
      throw new ApplicationException(res.getMessage());
    }
    createJobComponentBOM(jc, lo.getRouterevision(), sn, 2, usr);
  }

  private void createJobComponentBOM(JobComponentEntity jobComponent, RouteRevisionEntity routeRevision,
                                     int sn, int bomLevel, UserBase usr) {

    String msg;
    StormResult res = StormResult.emptySuccess();
    int nextBomLevel = bomLevel + 1;

    PrimaryDemandEntity pd = jobComponent.getPrimarydemand();
    Long jbprimarydemand_id = pd.getId();
    LocalDateTime prevStartDate = jobComponent.getDateDue();

    Long jsNewStatusId = stService.getInitStatusId(StatusAllowedJobStep.class, usr);
    if (jsNewStatusId == null) {
      msg = String.format("Заход: %s %s Маршрут %s",
        LangRU.get(StatusTransition.ERR_STATUS_NEW), jobComponent.getStormSingleString(), routeRevision.getStormSingleString());
      SCMOLog.queueLogRec(2, "planning", SCMOLog.OBJECT.Status, msg, usr, jbprimarydemand_id);
      SCMOLog.logsToDB(usr);
      return;
    }

    RouteRevision revision = dataSource.entity2Model(routeRevision, RouteRevision.class, null, null, entityManager);
    List<Step> steps = revision.listStepsByNumberDesc();

    for (int k = 0; k < steps.size(); k++) {
      Step step = steps.get(k);
      boolean lastStep = (k == 0); //TODO проверить надо ли
      boolean firstStep = (k == (steps.size() - 1)); //TODO проверить надо ли

      msg = String.format("Начало создания захода %s компонента %s", step.number, jobComponent.getStormSingleString());
      SCMOLog.queueLogRec(7, "planning", msg, usr, jbprimarydemand_id);

      JobStepEntity jobStep = new JobStepEntity();
      jobStep.setJobcomponent(jobComponent);
//    jobStep.setStep(em.getReference(StepEntity.class, step.getId()));
      jobStep.setQtyProduction(jobComponent.getQtyProduction());
      jobStep.setNumber(step.number);
      jobStep.setDescription(step.description);
      jobStep.setStatus(entityManager.getReference(StatusEntity.class, jsNewStatusId));
      jobStep.setManufacturingUnit(JPAHelper.getReference(ManufacturingUnitEntity.class, step.getManufacturingUnitIdRO(), entityManager));
      jobStep.setMlmNode(JPAHelper.getReference(MlmNodeEntity.class, step.mlm_node_id, entityManager));
      jobStep.setControlPoint(step.controlPoint);
      jobStep.setConfirmationCP(step.confirmationCP);
      jobStep.setSteptype(JPAHelper.getReference(StepTypeEntity.class, step.steptype_id, entityManager));
      jobStep.setFinishTime(step.finish_time != null ? step.finish_time : BigDecimal.ZERO);
      jobStep.setStepPlaningParms(MlmNode.STEPPLANNINGPARMS.BYSTEP.name());
      jobStep.setControlIssue(Site.CONTROL_ISSUE.NOT);
      jobStep.setAssembly(JPAHelper.getReference(AssemblyEntity.class, step.assembly_id, entityManager));
      jobStep.setResourceTimeMachine(step.resource_time_machine != null ? step.resource_time_machine : BigDecimal.ZERO);
      jobStep.setIsSumResourceTimeResourcegroup(step.is_sum_resource_time_resourcegroup != null ? step.is_sum_resource_time_resourcegroup : false);
      jobStep.setMainResourceType(StringUtils.isNotBlank(step.main_resource_type) ? ResourceType.valueOf(step.main_resource_type) : null);
      jobStep.setMainResourcegroup(JPAHelper.getReference(ResourceGroupEntity.class, step.main_resourcegroup_id, entityManager));
      jobStep.setForsetupResourcegroup(JPAHelper.getReference(ResourceGroupEntity.class, step.forsetup_resourcegroup_id, entityManager));
      jobStep.setSetupResourcegroup(JPAHelper.getReference(ResourceGroupEntity.class, step.setup_resourcegroup_id, entityManager));
      jobStep.setMoveTime(step.move_time.getValLocal());
      jobStep.setBufferOut(BigDecimal.ZERO);
      jobStep.setBufferIn(BigDecimal.ZERO);
      jobStep.setQueueTime(BigDecimal.ZERO);
      jobStep.setProductionTime(step.production_time != null ? step.production_time : BigDecimal.ZERO);
      jobStep.setIsProductionTimeFixed(step.is_production_time_fixed != null ? step.is_production_time_fixed : false);
      jobStep.setResourceTime(step.resource_time != null ? step.resource_time : BigDecimal.ZERO);
      jobStep.setIsSumResourceTime(step.getIsSumResourceTimeRO());
      jobStep.setFixedResourceTime(step.fixed_resource_time != null ? step.fixed_resource_time : BigDecimal.ZERO);
      jobStep.setSetupTime(step.setup_time != null ? step.setup_time : BigDecimal.ZERO);
      jobStep.setOffsetTime(step.offset_time != null ? step.offset_time : BigDecimal.ZERO);
//TODO проверить надо ли
//       if (lastStep) {
//        MlmNodeEntity mlmNode = JPAHelper.getReference(MlmNodeEntity.class, step.mlm_node_id, entityManager);
//        jobComponent.setLastJobStepMlmNode(mlmNode);
//      }
//      if (firstStep) {
//        MlmNodeEntity mlmNode = JPAHelper.getReference(MlmNodeEntity.class, step.mlm_node_id, entityManager);
//        jobComponent.setFirstJobStepMlmNode(mlmNode);
//      }
//TODO проверить надо ли
//      res = calcJobStep(jobStep, prevStartDate, jobStep.getQtyProduction(), jobComponent, usr, lastStep, globalPlan);
//      if (!res.wasSuccessful()) {
//        // Удаляем отвязанные компоненты
//        deleteOldJobComponent(usr, jbprimarydemand_id, listOldJobComponent);
//        msg = String.format("%s%s Маршрут %s",
//          SAVE_JOBSTEP_MSG, jobComponent.getStormSingleString(), routeRevision.presentAsSingleString());
//        SCMOLog.queueLogRec(2, "planning", msg, usr, jbprimarydemand_id);
//        SCMOLog.logsToDB(usr);
//        return;
//      }
      jobStep.setJobOperations(new ArrayList<>());
      jobStep.setJobComponents(new ArrayList<>());
      String jsSS = jobComponent.getItem().getName() + ": " + jobStep.getNumber();
      jobStep.setStormSingleString(jsSS);
      entityManager.persist(jobStep);

      // Компоненты
      List<JobComponentEntity> jcs = new ArrayList<>();
      List<Component> components = step.listPrimaryComponents();
      for (Component component : components) {
        if (component.getSkipBOMRO()) {
          continue;
        }
//TODO проверить надо ли
//        SystemParams systemParams = SystemParams.obtainRO();
//        if (systemParams.maxbomlevel < nextBomLevel) {
//          // Удаляем отвязанные компоненты
//          deleteOldJobComponent(usr, jbprimarydemand_id, listOldJobComponent);
//          log.warn(MAX_NEST_LEVEL_MSG
//            + nextBomLevel + COMPONENT_MSG + component.presentAsSingleString());
//          SCMOLog.logsToDB(usr);
//
//          retVal.setReturnBoolean(true);
//          retVal.setRes(res);
//          return retVal;
//        }

//TODO проверить надо ли
//        if (component.qty == null) {
//          msg = String.format("Компонент %s в ДСЕ %s пропущен. Количество == 0.",
//            component.presentAsSingleString(), jobComponent.getItem().getStormSingleString());
//          SCMOLog.queueLogRec(2, "planning", msg, usr, jbprimarydemand_id);
//          continue;
//        }

        // Расчет нового количества к производству
        BigDecimal qty_required = component.calcComponentQty(jobStep.getQtyProduction());
//TODO проверить надо ли
//        if (qty_required.compareTo(MAX_BIG_DECIMAL) > 0) {
//          // Удаляем отвязанные компоненты
//          deleteOldJobComponent(usr, jbprimarydemand_id, listOldJobComponent);
//          log.warn(MAX_BIG_DECIMAL_MSG + FOR_FIELD_NEST_LEVEL_MSG
//            + nextBomLevel + COMPONENT_MSG + component.presentAsSingleString());
//          SCMOLog.logsToDB(usr);
//
//          retVal.setReturnBoolean(true);
//          retVal.setRes(res);
//          return retVal;
//        }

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
          MlmNode mlmNode = StormEntity.byIDRO(MlmNode.class, mlmNodeId).orElse(null);
          Long calendarId = mlmNode.getJobCalendarIdRO();
          long tmpSec = jobCalendarService.toSec(arrivalDate, calendarId, null);
          tmpSec = tmpSec +
            (childJobComponent.calcOffset(qty_required).multiply(SECONDS_IN_HOUR)).longValue();
          childJobComponent.setDateDue(jobCalendarService.fromSecFwd(tmpSec, calendarId, null));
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
//          if (jobComponent.getBomLevel() == 1) {
//            if (pd != null && pd.getDemandType().equals(PrimaryDemand.DEMAND_TYPE.JOL)) {
//              MlmNode mlmNode = findByID(MlmNode.class, jobStep.getMlmNodeId());
//              if (mlmNode != null && mlmNode.getJobPlanBOMRO() != null) {
//                childJobComponent.setPlanBom(PrimaryDemand.PLAN_JOBORDER_BOM.valueOf(mlmNode.getJobPlanBOMRO()));
//              } else {
//                childJobComponent.setPlanBom(pd.getPlanBom());
//              }
//            }
//          }
        childJobComponent.setStormSingleString(childJobComponent.getItem().getName());

        entityManager.persist(childJobComponent);

        jcs.add(childJobComponent);

        RouteRevisionEntity childRevision = entityManager
          .createQuery("select rr from RouteRevisionRestrictionModelEntity e " +
            "join e.routerevision rr " +
            "where e.model.code = 'BR' " +
            "  and rr.route.item.id = :itemId " +
            "  and :sn between e.snFrom and e.snTo", RouteRevisionEntity.class)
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
            childJobComponentExt.setServiceType(childRevisionExt.getServiceType());
            childJobComponentExt.setShipper(childRevisionExt.getShipper());
            childJobComponentExt.setShipperAddress(childRevisionExt.getShipperAddress());
            childJobComponentExt.setReceiver(childRevisionExt.getReceiver());
            childJobComponentExt.setReceiverAddress(childRevisionExt.getReceiverAddress());
            childJobComponentExt.setForeman(childRevisionExt.getForeman());
            childJobComponentExt.setContractor(childRevisionExt.getContractor());
            childJobComponentExt.setContract(childRevisionExt.getContract());

            entityManager.persist(childJobComponentExt);
          }
          //Уходим в рекурсию
          createJobComponentBOM(childJobComponent, childRevision, sn, nextBomLevel, usr);
        }
      }

      jobStep.setJobComponents(jcs);
//      if (!zeroQty) {
//        prevJobStep = jobStep;
//        hasJobStep = true;
//      }
//      prevStartDate = jobStep.getDateStart();
//      if (jobStep.getDateStart() != null && minDateStart.compareTo(jobStep.getDateStart()) > 0) {
//        minDateStart = jobStep.getDateStart();
//      }
    }
  }

}
