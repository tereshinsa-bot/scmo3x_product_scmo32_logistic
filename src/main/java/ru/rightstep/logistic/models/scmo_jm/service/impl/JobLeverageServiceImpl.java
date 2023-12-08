package ru.rightstep.logistic.models.scmo_jm.service.impl;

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
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.core.domain.entity.mdm.ClassifierAttributeEntity;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.scmo.base.StormEntityHelper;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ServiceTypeEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.TransportationTypeEntity;
import ru.rightstep.logistic.init.InitLogisticData.ClassifierCodes;
import ru.rightstep.logistic.models.scmo_jm.JobLeverage;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_mdm.ItemLogistic;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.domain.entity.mlm.SiteEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_jm.JobComponent;
import ru.rightstep.scmo.models.scmo_jm.StatusAllowedJobStep;
import ru.rightstep.scmo.models.scmo_mdm.ClassifierAttrEntityValueComplex;
import ru.rightstep.scmo.models.scmo_mdm.Item;
import ru.rightstep.scmo.models.scmo_mdm.ItemInventoryGroup;
import ru.rightstep.scmo.models.scmo_mdm.ItemPlanningGroup;
import ru.rightstep.scmo.models.scmo_mdm.service.IClassifierService;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_mlm.Site;
import ru.rightstep.scmo.models.scmo_mlm.SiteType;
import ru.rightstep.scmo.models.scmo_pdm.Component;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.scmo.models.scmo_pdm.RouteRevision;
import ru.rightstep.scmo.models.scmo_pdm.service.IRouteRevisionService;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service(JobLeverageServiceImpl.BEAN_NAME)
public class JobLeverageServiceImpl extends ServiceCommon implements JobLeverageService {

  public final static String BEAN_NAME = "JobLeverageServiceImpl";

  @Autowired
  private JobLeverageService self;

  @Autowired
  private IRouteRevisionService routeRevisionService;

  @Autowired
  private IDataSource dataSource;

  @Autowired
  private IClassifierService classifierService;

  @Autowired
  private StatusTransitionService stService;


  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public Long createLeverage(JobLeverage leverage, UserBase usr) {
    if (leverage == null) {
      return 0L;
    }
    if (ScmoTools.isEmptyId(leverage.serviceType_id) ||
      ScmoTools.isEmptyId(leverage.shipper_id) || ScmoTools.isEmptyId(leverage.shipperAddress_id) ||
      ScmoTools.isEmptyId(leverage.receiver_id) || ScmoTools.isEmptyId(leverage.receiverAddress_id)) {
      throw new ApplicationException("Атрибуты \"Тип услуги\", \"Грузоотправитель\", \"Адрес грузоотправителя\", \"Грузополучатель\", \"Адрес грузополучателя\" не должны быть пустыми.");
    }
    StormResult res;
    if (ScmoTools.isEmptyId(leverage.primarydemand_id)) {
      throw new ApplicationException("Логистическая зявка не должна быть пустой.");
    }

    Long itemId;
    Route route;
    Long vertexItemClassificationId = null;

    ItemEntity itemEn = entityManager
      .createQuery("select e.item from ItemLogisticEntity e " +
        "where e.serviceType.id = :serviceTypeId " +
        "  and e.shipper.id = :shipperId " +
        "  and e.shipperAddress.id = :shipperAddressId " +
        "  and e.receiver.id = :receiverId " +
        "  and e.receiverAddress.id = :receiverAddressId " +
        "  and e.item.itemtype.code = :itemType", ItemEntity.class)
      .setParameter("serviceTypeId", leverage.serviceType_id)
      .setParameter("shipperId", leverage.shipper_id)
      .setParameter("shipperAddressId", leverage.shipperAddress_id)
      .setParameter("receiverId", leverage.receiver_id)
      .setParameter("receiverAddressId", leverage.receiverAddress_id)
      .setParameter("itemType", ItemTypeEntity.Codes.LOGISTIC_LEVERAGE)
      .getResultStream().findAny().orElse(null);
    if (itemEn != null) {
      itemId = itemEn.getId();
    } else {
      // Аналогичного плеча нет. Создаем новую ТМЦ.
      ServiceTypeEntity serviceType = entityManager.find(ServiceTypeEntity.class, leverage.serviceType_id);
      ContractorEntity shipper = entityManager.find(ContractorEntity.class, leverage.shipper_id);
      ContractorAddressEntity shipperAddress = entityManager.find(ContractorAddressEntity.class, leverage.shipperAddress_id);
      ContractorEntity receiver = entityManager.find(ContractorEntity.class, leverage.receiver_id);
      ContractorAddressEntity receiverAddress = entityManager.find(ContractorAddressEntity.class, leverage.receiverAddress_id);
      Long itemtypeId = entityManager
        .createQuery("select e.id from ItemTypeEntity e where e.code = :code", Long.class)
        .setParameter("code", ItemTypeEntity.Codes.LOGISTIC_LEVERAGE)
        .getResultStream().findAny().orElse(null);
      Long itemplanninggroupId = entityManager
        .createQuery("select e.id from ItemPlanningGroupEntity e where e.code = :code", Long.class)
        .setParameter("code", ItemPlanningGroup.SYSTEM_LOGISTIC_CODE)
        .getResultStream().findAny().orElse(null);
      Long iteminventorygroupId = entityManager
        .createQuery("select e.id from ItemInventoryGroupEntity e where e.code = :code", Long.class)
        .setParameter("code", ItemInventoryGroup.SYSTEM_PROJECT_CODE)
        .getResultStream().findAny().orElse(null);
      Long umId = entityManager
        .createQuery("select e.id from UnitMeasureEntity e where e.code = '796'", Long.class)
        .getResultStream().findAny().orElse(null);
      vertexItemClassificationId = entityManager
        .createQuery("select e.id from ClassifierEntity e where e.code = :code", Long.class)
        .setParameter("code", ClassifierCodes.VERTEX_ITEM)
        .getResultStream().findAny().orElse(null);

      Item item = new Item();
      item.name = String.format("Плечо %s %s %s - %s %s", serviceType.getName(),
        shipper.getName(), shipperAddress.getFullAddress(), receiver.getName(), receiverAddress.getFullAddress());
      item.itemtype_id = itemtypeId;
      item.itemplanninggroup_id = itemplanninggroupId;
      item.iteminventorygroup_id = iteminventorygroupId;
      item.unitmeasure_id = umId;
      setItemExternalCols(leverage, item); // Заполним значения атрибутов ItemLogistic из соответствующих атрибутов JobLeverage
      MetaEntityField mefItem = MetaEntityField.getFieldMeta(Item.class, "logisticClassification_id");
      mefItem.fld(item, vertexItemClassificationId);
      res = item.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
      itemId = item.id;

      // Создаем новый технологический маршрут. Через JPA, чтобы не создавать ревизию по умолчанию.
      SiteEntity siteEn = null;
      if (ScmoTools.isNotEmptyId(leverage.foreman_id)) {
        EmployeeEntity foreman = entityManager.find(EmployeeEntity.class, leverage.foreman_id);
        if (foreman != null && foreman.getMlmNode() != null) {
          siteEn = foreman.getMlmNode().getSite();
        }
      }
      if (siteEn == null) {
        siteEn = getLogisticSite();
      }
      RouteEntity routeEn = new RouteEntity();
      routeEn.setItem(JPAHelper.getReference(ItemEntity.class, item.id, entityManager));
      routeEn.setName(Route.ROUTE_TYPE.LOGISTIC_ROUTE.getRuName());
      routeEn.setRouteType(Route.ROUTE_TYPE.LOGISTIC_ROUTE);
      routeEn.setSite(siteEn);
      routeEn.setIsPrimary(true);
      routeEn.setStormSingleString(routeEn.getName());
      entityManager.persist(routeEn);
      route = dataSource.entity2Model(routeEn, Route.class, null, null, entityManager);
      // Ревизия (плечо маршрута)
      RouteRevision routeRevision = new RouteRevision();
      routeRevision.route_id = route.id;
      routeRevision.name = routeRevisionService.nextRevisionName(route);
      routeRevision.routerevision_version = 0L;
      routeRevision.copyBOM = false; //иначе при создании будет копироваться ТСИ последней ревизии
/*TODO убедиться что это действительно надо
    Long vertexRevisionClassificationId = entityManager
      .createQuery("select e.id from ClassifierEntity e where e.code = :code", Long.class)
      .setParameter("code", ClassifierCodes.VERTEX_REVISION)
      .getResultStream().findAny().orElse(null);
    MetaEntityField mefRrev = MetaEntityField.getFieldMeta(routeRevision.class, "logisticClassification_id");
    mefRrev.fld(routeRevision, vertexRevisionClassificationId);
*/
      setRouteRevisionExternalCols(leverage, routeRevision); // Заполним значения атрибутов RouteRevisionLogistic из соответствующих атрибутов JobLeverage
      res = routeRevision.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
      // Заполним значения атрибутов классификаторов
      setClassifierAttrValues(routeRevision, vertexItemClassificationId, itemId); //ТМЦ
//TODO убедиться что это действительно надо    setClassifierAttrValues(routeRevision, vertexRevisionClassificationId, routeRevision.id); //Плечо (ревизия)
    }
    // Созданное плечо добавим в ПСИ логистической заявки
    JobComponentEntity jobComponent = addLeverageToBom(leverage, itemId, usr);
    // Перевесить дочерние плечи родителя на это плечо
    Long exclCompId = jobComponent.getId(); //себя не перевешиваем
    Long oldStepId = jobComponent.getJobstep().getId();
    Long newStepId = jobComponent.getJobSteps().get(0).getId();
    moveLeverages(oldStepId, newStepId, null, exclCompId);

    return jobComponent.getId();
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void deleteLeverage(JobLeverage leverage, UserBase usr) {
    if (leverage == null) {
      return;
    }
    JobComponentEntity jc = entityManager.find(JobComponentEntity.class, leverage.id);
    if (jc == null) {
      return;
    }
    Long jsId = null;
    if (jc.getJobSteps() != null && !jc.getJobSteps().isEmpty()) {
      jsId = jc.getJobSteps().get(0).getId(); //д.б. только один заход
    }
    Long newJsId = null;
    if (jc.getJobstep() != null) {
      newJsId = jc.getJobstep().getId();
    }
    // Перевесить дочерние плечи на родительское плечо
    moveLeverages(jsId, newJsId, null, null);
    // Исключение плеча из маршрута логистической заявки
    for (JobStepEntity js : jc.getJobSteps()) {
      entityManager.remove(js);
    }
    // Удалить расширение модели
    List<JobComponentLogisticEntity> jcExtList = entityManager
      .createQuery("select e from JobComponentLogisticEntity e where e.jobcomponent.id = :id", JobComponentLogisticEntity.class)
      .setParameter("id", leverage.id)
      .getResultList();
    for (JobComponentLogisticEntity jcExt : jcExtList) {
      entityManager.remove(jcExt);
    }
    entityManager.remove(jc);
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public Long updateLeverage(JobLeverage leverage, UserBase usr) {
    if (leverage == null) {
      return 0L;
    }
    if (ScmoTools.isEmptyId(leverage.serviceType_id) ||
      ScmoTools.isEmptyId(leverage.shipper_id) || ScmoTools.isEmptyId(leverage.shipperAddress_id) ||
      ScmoTools.isEmptyId(leverage.receiver_id) || ScmoTools.isEmptyId(leverage.receiverAddress_id)) {
      throw new ApplicationException("Атрибуты \"Тип услуги\", \"Грузоотправитель\", \"Адрес грузоотправителя\", \"Грузополучатель\", \"Адрес грузополучателя\" не должны быть пустыми.");
    }
    StormResult res;
    Long jobComponentId = leverage.id;
    JobComponent jobComponent = StormEntity.findByID(JobComponent.class, jobComponentId);
    if (jobComponent == null) {
      return self.createLeverage(leverage, usr); // Если вдруг пришло плечо которого нет, надо его создать
    }
    Long jsId = jobComponent.findFirstJobStep() != null ? jobComponent.findFirstJobStep().id : null;

    JobLeverage dbLeverage = StormEntity.findByIDInNewTransRO(JobLeverage.class, jobComponentId);
    boolean indexChanged = dbLeverage != null && !Objects.equals(leverage.parent_item_id, dbLeverage.parent_item_id); //изменился порядок следования плеча
    boolean keyChanged = dbLeverage != null && //изменились ключевые атрибуты плеча
      (
        !Objects.equals(leverage.serviceType_id, dbLeverage.serviceType_id) ||
          !Objects.equals(leverage.shipper_id, dbLeverage.shipper_id) ||
          !Objects.equals(leverage.shipperAddress_id, dbLeverage.shipperAddress_id) ||
          !Objects.equals(leverage.receiver_id, dbLeverage.receiver_id) ||
          !Objects.equals(leverage.receiverAddress_id, dbLeverage.receiverAddress_id)
      );
    if (indexChanged) {
      // Перевесить дочерние плечи на родительское плечо
      if (jsId != null) {
        moveLeverages(jsId, jobComponent.jobstep_id, null, null);
      }
      if (!keyChanged) {
        // Перевесить плечо на новое место в ПСИ
        JobComponentEntity parentJc = getParentLeverage(leverage);
        if (parentJc.getJobSteps() == null || parentJc.getJobSteps().isEmpty()) {
          throw new ApplicationException("У следующего плеча отсутствует заход.");
        }
        Long oldStepId = jobComponent.jobstep_id;
        Long newStepId = parentJc.getJobSteps().get(0).getId();
        moveLeverages(oldStepId, newStepId, jobComponentId, null);

        // Перевесить дочерние плечи с родителя на это плечо
        if (jsId != null) {
          // Компонент изменился, перечитаем его
          StormCache.remove(JobComponent.class, jobComponentId);
          jobComponent = StormEntity.findByID(JobComponent.class, jobComponentId);
          oldStepId = jobComponent.jobstep_id;
          newStepId = jsId;
          moveLeverages(oldStepId, newStepId, null, jobComponentId);
        }
      }
    }
    if (keyChanged) {
      // Необходимо пересоздать плечо, т.к это уже новая ТМЦ.
      self.deleteLeverage(leverage, usr); //тут же перевешиваются дочерние плечи на родительское плечо, если еще нет (if (indexChanged))
      // Обновлять уже ничего не надо, поэтому сразу выходим
      return self.createLeverage(leverage, usr); //тут же перевешиваются дочерние плечи с родителя на созданное плечо
    }

    // Обновить прочие атрибуты плеча
    JobComponentEntity jc = entityManager.find(JobComponentEntity.class, jobComponentId);
    if (jsId != null && dbLeverage != null) {
      JobStepEntity js = entityManager.find(JobStepEntity.class, jsId);
      if (!Objects.equals(leverage.production_time, dbLeverage.production_time)) {
        js.setProductionTime(leverage.production_time);
      }
      if (!Objects.equals(leverage.foreman_id, dbLeverage.foreman_id)) {
        MlmNodeEntity mlmNode = getMlmNodeByForeman(leverage.foreman_id);
        if (mlmNode != null) {
          js.setMlmNode(mlmNode);
          jc.setFirstJobStepMlmNode(mlmNode);
          jc.setLastJobStepMlmNode(mlmNode);
        }
      }
    }

    JobComponentLogisticEntity jcExt = entityManager
      .createQuery("select e from JobComponentLogisticEntity e where e.jobcomponent.id = :id", JobComponentLogisticEntity.class)
      .setParameter("id", jobComponentId)
      .getResultStream().findAny().orElse(null);
    if (jcExt == null) {
      jcExt = new JobComponentLogisticEntity();
      jcExt.setJobcomponent(jc);
      entityManager.persist(jcExt);
    }
    EmployeeEntity foreman = leverage.foreman_id != null ? entityManager.find(EmployeeEntity.class, leverage.foreman_id) : null;
    ContractorEntity contractor = leverage.contractor_id != null ? entityManager.find(ContractorEntity.class, leverage.contractor_id) : null;
    ContractEntity contract = leverage.contract_id != null ? entityManager.find(ContractEntity.class, leverage.contract_id) : null;
    TransportationTypeEntity transportationType = leverage.transportationType_id != null ? entityManager.find(TransportationTypeEntity.class, leverage.transportationType_id) : null;
    ContractorContactEntity shipperContact = leverage.shipperContact_id != null ? entityManager.find(ContractorContactEntity.class, leverage.shipperContact_id) : null;
    ContractorContactEntity receiverContact = leverage.receiverContact_id != null ? entityManager.find(ContractorContactEntity.class, leverage.receiverContact_id) : null;
    ContractorContactEntity contractorContact = leverage.contractorContact_id != null ? entityManager.find(ContractorContactEntity.class, leverage.contractorContact_id) : null;
    jcExt.setForeman(foreman);
    jcExt.setContractor(contractor);
    jcExt.setContract(contract);
    jcExt.setTransportationType(transportationType);
    jcExt.setShipperContact(shipperContact);
    jcExt.setReceiverContact(receiverContact);
    jcExt.setContractorContact(contractorContact);
    jcExt.setContractorNotification(leverage.contractorNotification);
    jcExt.setDocumentsReceived(leverage.documentsReceived);

    Item item = StormEntity.findByID(Item.class, leverage.item_id);
    setItemExternalCols(leverage, item); // Заполним значения атрибутов ItemLogistic из соответствующих атрибутов JobLeverage
    res = item.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }
    return jobComponentId;
  }

  /**
   * Добавление плеча в маршрут логистической заявки (ПСИ)
   *
   * @param leverage плечо заявки
   * @param itemId   ID ТМЦ плеча
   * @param usr      пользователь
   * @return созданный компонент
   */
  private JobComponentEntity addLeverageToBom(JobLeverage leverage, Long itemId, UserBase usr) {
    JobComponentEntity parentJc = getParentLeverage(leverage);
    if (parentJc.getJobSteps() == null || parentJc.getJobSteps().isEmpty()) {
      throw new ApplicationException("У следующего плеча отсутствует заход.");
    }
    JobStepEntity jobStep = parentJc.getJobSteps().get(0);
    ItemEntity item = entityManager.find(ItemEntity.class, itemId);
    MlmNodeEntity mlmNode = getMlmNodeByForeman(leverage.foreman_id);

    JobComponentEntity jc = new JobComponentEntity();
    jc.setJobstep(jobStep);
    jc.setBomLevel(parentJc.getBomLevel() + 1);
    jc.setPrimarydemand(parentJc.getPrimarydemand());
    jc.setQtyBom(BigDecimal.ONE);
    jc.setIsQtyFixed(parentJc.getIsQtyFixed());
    jc.setItem(item);
    jc.setComponentItem(null);
    jc.setIsMain(true);
    jc.setIssueTo(Component.ISSUE_TO.ALL);
    jc.setIsPrimary(true);
    jc.setQtyDemand(jc.calcProductionQty(parentJc.getQtyDemand()));
    jc.setSubprimarydemand(parentJc.getSubprimarydemand() != null ? parentJc.getSubprimarydemand() : null);
    jc.setQtyRequired(jc.getQtyDemand());
    jc.setParentJobComponent(parentJc);
    jc.setRootJobComponent(StormEntityHelper.coalesce(parentJc.getRootJobComponent(), parentJc));
    jc.setUnitmeasure(jc.getItem().getUnitmeasure());
    jc.setNumber(1);
    jc.setOffsetTime(BigDecimal.ZERO);
    jc.setDateDue(jobStep.getDateArrival());
    jc.setDateStart(jc.getDateDue());
    jc.setDateCalcStart(jc.getDateDue());
    jc.setStormSingleString(jc.getItem().getName());
    jc.setLastJobStepMlmNode(mlmNode);
    jc.setFirstJobStepMlmNode(mlmNode);
    entityManager.persist(jc);

    EmployeeEntity foreman = leverage.foreman_id != null ? entityManager.find(EmployeeEntity.class, leverage.foreman_id) : null;
    ContractorEntity contractor = leverage.contractor_id != null ? entityManager.find(ContractorEntity.class, leverage.contractor_id) : null;
    ContractEntity contract = leverage.contract_id != null ? entityManager.find(ContractEntity.class, leverage.contract_id) : null;
    TransportationTypeEntity transportationType = leverage.transportationType_id != null ? entityManager.find(TransportationTypeEntity.class, leverage.transportationType_id) : null;
    ContractorContactEntity shipperContact = leverage.shipperContact_id != null ? entityManager.find(ContractorContactEntity.class, leverage.shipperContact_id) : null;
    ContractorContactEntity receiverContact = leverage.receiverContact_id != null ? entityManager.find(ContractorContactEntity.class, leverage.receiverContact_id) : null;
    ContractorContactEntity contractorContact = leverage.contractorContact_id != null ? entityManager.find(ContractorContactEntity.class, leverage.contractorContact_id) : null;
    JobComponentLogisticEntity jcExt = new JobComponentLogisticEntity();
    jcExt.setJobcomponent(jc);
    jcExt.setForeman(foreman);
    jcExt.setContractor(contractor);
    jcExt.setContract(contract);
    jcExt.setTransportationType(transportationType);
    jcExt.setShipperContact(shipperContact);
    jcExt.setReceiverContact(receiverContact);
    jcExt.setContractorContact(contractorContact);
    jcExt.setContractorNotification(leverage.contractorNotification);
    jcExt.setDocumentsReceived(leverage.documentsReceived);
    entityManager.persist(jcExt);

    // Заход компонента
    Long jsNewStatusId = stService.getInitStatusId(StatusAllowedJobStep.class, usr);

    JobStepEntity js = new JobStepEntity();
    js.setJobcomponent(jc);
    js.setQtyProduction(jc.getQtyProduction());
    js.setNumber(10);
    js.setStatus(entityManager.getReference(StatusEntity.class, jsNewStatusId));
    js.setMlmNode(mlmNode);
//TODO    js.setSteptype(JPAHelper.getReference(StepTypeEntity.class, step.steptype_id, entityManager));
    js.setStepPlaningParms(MlmNode.STEPPLANNINGPARMS.BYSTEP.name());
    js.setControlIssue(Site.CONTROL_ISSUE.NOT);
    js.setProductionTime(leverage.production_time);
    js.setIsProductionTimeFixed(false);
    String jsSS = jc.getItem().getName() + ": " + js.getNumber();
    js.setStormSingleString(jsSS);
//TODO даты захода
//    StormResult res = calcJobStep(js, prevStartDate, js.getQtyProduction(), jc, usr, lastStep, false);
//    if (!res.wasSuccessful()) {
//      throw new ApplicationException(res.getLastMessage());
//    }
    entityManager.persist(js);

    List<JobStepEntity> jsList = new ArrayList<>();
    jsList.add(js);
    jc.setJobSteps(jsList);

    return jc;
  }

  private MlmNodeEntity getMlmNodeByForeman(Long foremanId) {
    MlmNodeEntity mlmNode = null;
    if (ScmoTools.isNotEmptyId(foremanId)) {
      EmployeeEntity foreman = entityManager.find(EmployeeEntity.class, foremanId);
      if (foreman != null) {
        mlmNode = foreman.getMlmNode();
      }
    }
    if (mlmNode == null) {
      mlmNode = getLogisticSite();
    }
    return mlmNode;
  }

  /**
   * Поиск родительского плеча по ТМЦ родителя
   *
   * @param leverage плечо заявки
   * @return родительский компонент
   */
  private JobComponentEntity getParentLeverage(JobLeverage leverage) {
    JobComponentEntity parentJc;
    if (leverage.parent_item_id != null) {
      parentJc = entityManager
        .createQuery("select e from JobComponentEntity e " +
          "where e.primarydemand.id = :primarydemandId " +
          "  and e.item.id = :parentItemId", JobComponentEntity.class)
        .setParameter("primarydemandId", leverage.primarydemand_id)
        .setParameter("parentItemId", leverage.parent_item_id)
        .getResultStream().findAny().orElse(null);
    } else {
      //самое верхнее плечо
      parentJc = entityManager
        .createQuery("select e from JobComponentEntity e " +
          "where e.primarydemand.id = :primarydemandId " +
          "  and e.bomLevel = 1", JobComponentEntity.class)
        .setParameter("primarydemandId", leverage.primarydemand_id)
        .getResultStream().findAny().orElse(null);
    }
    if (parentJc == null) {
//      res = StormResult.processError(StormResult.Action.EXEC, usr, true, String.format(LangRU.get(JobLeverage.ERR_STANDARD_ROUTE), leverage.presentAsSingleString()));
      throw new ApplicationException("Не найдено следующее плечо.");
    }
    return parentJc;
  }

  /**
   * Перемещение плеч с одного родителя на другого
   *
   * @param oldJobStepId  ID старого родительского захода
   * @param newJobStepId  ID нового родительского захода
   * @param inclJobCompId ID компонента, который надо переместить
   * @param exclJobCompId ID компонента, который НЕ надо перемещать
   */
  private void moveLeverages(Long oldJobStepId, Long newJobStepId, Long inclJobCompId, Long exclJobCompId) {
    if (oldJobStepId == null || newJobStepId == null) {
      return;
    }
    if (exclJobCompId == null) {
      exclJobCompId = StormEntity.EMPTY_ID;
    }
    List<JobComponentEntity> jcs = entityManager
      .createQuery("select e from JobComponentEntity e " +
        "where e.jobstep.id = :jsId and e.id != :exclJcId", JobComponentEntity.class)
      .setParameter("jsId", oldJobStepId)
      .setParameter("exclJcId", exclJobCompId)
      .getResultList();
    if (inclJobCompId != null) {
      jcs = jcs.stream().filter(jc -> jc.getId().equals(inclJobCompId)).collect(Collectors.toList());
    }
    if (jcs.isEmpty()) {
      return;
    }
    JobStepEntity newJs = entityManager.find(JobStepEntity.class, newJobStepId);
    if (newJs == null) {
      throw new ApplicationException("Не найден заход.");
    }
    JobComponentEntity parentJc = newJs.getJobcomponent();
    for (JobComponentEntity jc : jcs) {
      jc.setJobstep(newJs);
      jc.setBomLevel(parentJc.getBomLevel() + 1);
      jc.setParentJobComponent(parentJc);
      updateChildrenBomLevel(jc);
    }
  }

  /**
   * Обновление bomLevel вниз по дереву ПСИ
   */
  private void updateChildrenBomLevel(JobComponentEntity jobComponent) {
    if (jobComponent == null) {
      return;
    }
    List<JobComponentEntity> jcs = entityManager
      .createQuery("select e from JobComponentEntity e " +
        "where e.parentJobComponent.id = :jcId", JobComponentEntity.class)
      .setParameter("jcId", jobComponent.getId())
      .getResultList();
    for (JobComponentEntity childJc : jcs) {
      childJc.setBomLevel(jobComponent.getBomLevel() + 1);
      updateChildrenBomLevel(childJc); //уходим в рекурсию
    }
  }

  /**
   * Копирование значений атрибутов из JobLeverage в RouteRevisionLogistic по совпадению наименования атрибута
   */
  private void setRouteRevisionExternalCols(JobLeverage leverage, RouteRevision routeRevision) {
    List<MetaEntityField> rrevCols = MetaEntityField.getEntityBaseColumns(RouteRevision.class).stream()
      .filter(mef -> RouteRevisionLogistic.class.getName().equals(mef.extensionClass))
      .collect(Collectors.toList());
    for (MetaEntityField mefRrev : rrevCols) {
      MetaEntityField mefLeverage = MetaEntityField.getFieldMeta(JobLeverage.class, mefRrev.field_name);
      if (mefLeverage != null) {
        mefRrev.fld(routeRevision, mefLeverage.fld(leverage));
      }
    }
  }

  /**
   * Копирование значений атрибутов из JobLeverage в ItemLogistic по совпадению наименования атрибута
   */
  private void setItemExternalCols(JobLeverage leverage, Item item) {
    List<MetaEntityField> itemCols = MetaEntityField.getEntityBaseColumns(Item.class).stream()
      .filter(mef -> ItemLogistic.class.getName().equals(mef.extensionClass))
      .collect(Collectors.toList());
    for (MetaEntityField mefItem : itemCols) {
      MetaEntityField mefLeverage = MetaEntityField.getFieldMeta(JobLeverage.class, mefItem.field_name);
      if (mefLeverage != null) {
        mefItem.fld(item, mefLeverage.fld(leverage));
      }
    }
  }

  /**
   * Заполнение значений атрибутов классификатора.<br>
   * <b>Обозначения атрибутов классификатора должны в точности соответствовать RU обозначению атрибутов в RouteRevision !!!</b>
   */
  private void setClassifierAttrValues(RouteRevision routeRevision, Long logisticClassificationId, Long entityId) {
    if (logisticClassificationId != null && entityId != null &&
      routeRevision.externalCols != null && !routeRevision.externalCols.isEmpty()) {
      Map<String, String> rrevCols = MetaEntityField.getEntityBaseColumns(RouteRevision.class).stream()
        .filter(mef -> routeRevision.externalCols.keySet().contains(mef.field_name))
        .collect(Collectors.toMap(mef -> mef.columnNameRU, mef -> mef.field_name, (f, s) -> f));
      Map<String, ClassifierAttributeEntity> attributes = classifierService.getMapClassifierAttr(logisticClassificationId);

      ClassifierAttrEntityValueComplex rec = new ClassifierAttrEntityValueComplex();
      rec.classifier_id = logisticClassificationId;
      rec.entityId = entityId;
      rec.entityClass = ItemEntity.class.getSimpleName();
      for (String fldName : attributes.keySet()) {
        if (rrevCols.containsKey(fldName) && routeRevision.externalCols.containsKey(rrevCols.get(fldName))) {
          rec.setDynamicFieldValue(fldName, routeRevision.externalCols.get(rrevCols.get(fldName)));
        }
      }
      try {
        classifierService.saveClassifierAttrEntityValues(rec);
      } catch (Exception ex) {
        log.error(ex.getLocalizedMessage(), ex);
        throw new ApplicationException(ex.getLocalizedMessage());
      }
    }
  }

  private SiteEntity getLogisticSite() {
    SiteEntity siteEn = entityManager
      .createQuery("select e from SiteEntity e " +
        "where e.siteType.siteType = :siteType", SiteEntity.class)
      .setParameter("siteType", SiteType.SITE_TYPE.LOGISTIC_SITE)
      .getResultStream().findAny().orElse(null);
    return siteEn;
  }

}
