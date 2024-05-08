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

import org.apache.commons.lang3.StringUtils;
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
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.init.InitLogisticData.ClassifierCodes;
import ru.rightstep.logistic.models.scmo_jm.*;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.logistic.models.scmo_mdm.ItemLog;
import ru.rightstep.logistic.models.scmo_mdm.ItemLogistic;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic;
import ru.rightstep.logistic.models.scmo_pdm.service.IRouteRevisionServiceLogistic;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.domain.entity.mlm.SiteEntity;
import ru.rightstep.scmo.domain.entity.mlm.StockNodeEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteEntity;
import ru.rightstep.scmo.models.scmo_adm.*;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_jm.JobComponent;
import ru.rightstep.scmo.models.scmo_mdm.ClassifierAttrEntityValueComplex;
import ru.rightstep.scmo.models.scmo_mdm.ItemInventoryGroup;
import ru.rightstep.scmo.models.scmo_mdm.ItemPlanningGroup;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_mdm.service.IClassifierService;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_mlm.Site;
import ru.rightstep.scmo.models.scmo_mlm.SiteType;
import ru.rightstep.scmo.models.scmo_pdm.Component;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.scmo.models.scmo_pdm.service.IRouteRevisionService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_jm.TransportationLog.ERR_LEVERAGE_STATUS;
import static ru.rightstep.scmo.storm.base.StormEntity.*;

@Service(JobLeverageServiceImpl.BEAN_NAME)
public class JobLeverageServiceImpl extends ServiceCommon implements JobLeverageService {

  public final static String BEAN_NAME = "JobLeverageServiceImpl";

  @Autowired
  private JobLeverageService self;

  @Autowired
  private IRouteRevisionService routeRevisionService;

  @Autowired
  private IRouteRevisionServiceLogistic routeRevisionServiceLogistic;

  @Autowired
  private IDataSource dataSource;

  @Autowired
  private IClassifierService classifierService;

  @Autowired
  protected StatusTransitionService stService;

  @Autowired
  protected IWorkflowService wfService;

  @Autowired
  protected LogisticsOrderService logisticsOrderService;


  //TODO после перевода TransportationLog на AbstractLeverageLog объединить TrDoc(Sub)Aggregator c MhDoc(Sub)Aggregator
  private class TrDocAggregator {
    private Long shipper_id;
    private Long shipperAddress_id;
    private Long receiver_id;
    private Long receiverAddress_id;
    private Long transportationType_id;

    public TrDocAggregator(TransportationLog leverage) {
      this.shipper_id = leverage.shipper_id;
      this.shipperAddress_id = leverage.shipperAddress_id;
      this.receiver_id = leverage.receiver_id;
      this.receiverAddress_id = leverage.receiverAddress_id;
      this.transportationType_id = leverage.transportationType_id;
    }

    @Override
    public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("sh:").append(this.shipper_id).append(";")
        .append("sa:").append(this.shipperAddress_id).append(";")
        .append("rv:").append(this.receiver_id).append(";")
        .append("ra:").append(this.receiverAddress_id).append(";")
        .append("tt:").append(this.transportationType_id).append(";")
      ;
      return sb.toString();
    }

    @Override
    public int hashCode() {
      return this.toString().hashCode();
    }

    @Override
    public boolean equals(Object obj) {
      return this.hashCode() == obj.hashCode();
    }

    public Long getShipper_id() {
      return shipper_id;
    }
    public Long getShipperAddress_id() {
      return shipperAddress_id;
    }
    public Long getReceiver_id() {
      return receiver_id;
    }
    public Long getReceiverAddress_id() {
      return receiverAddress_id;
    }
    public Long getTransportationType_id() {
      return transportationType_id;
    }
  }

  private class TrDocSubAggregator extends TrDocAggregator {
    private Long contractor_id;
    private Long contract_id;

    public TrDocSubAggregator(TransportationLog leverage) {
      super(leverage);
      this.contractor_id = leverage.contractor_id;
      this.contract_id = leverage.contract_id;
      if (this.contract_id != null) {
        ContractEntity contract = entityManager.find(ContractEntity.class, this.contract_id);
        if (contract != null && contract.getView().getRootContract() != null) {
          this.contract_id = contract.getView().getRootContract().getId();
        }
        if (contract != null && this.contractor_id == null && contract.getContractor() != null) {
          this.contractor_id = contract.getContractor().getId();
        }
      }
    }

    @Override
    public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("sh:").append(this.getShipper_id()).append(";")
        .append("sa:").append(this.getShipperAddress_id()).append(";")
        .append("rv:").append(this.getReceiver_id()).append(";")
        .append("ra:").append(this.getReceiverAddress_id()).append(";")
        .append("tt:").append(this.getTransportationType_id()).append(";")
        .append("cr:").append(this.contractor_id).append(";")
        .append("ct:").append(this.contract_id).append(";")
      ;
      return sb.toString();
    }

    public Long getContractor_id() {
      return contractor_id;
    }
    public Long getContract_id() {
      return contract_id;
    }
  }

  private class MhDocAggregator {
    private Long shipper_id;
    private Long shipperAddress_id;
    private Long receiver_id;
    private Long receiverAddress_id;
    private Long contractor_id;

    public MhDocAggregator(MultipurposeHaulLog leverage) {
      this.shipper_id = leverage.shipper_id;
      this.shipperAddress_id = leverage.shipperAddress_id;
      this.receiver_id = leverage.receiver_id;
      this.receiverAddress_id = leverage.receiverAddress_id;
      this.contractor_id = leverage.contractor_id;
    }

    @Override
    public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("sh:").append(this.getShipper_id()).append(";")
        .append("sa:").append(this.getShipperAddress_id()).append(";")
        .append("rv:").append(this.getReceiver_id()).append(";")
        .append("ra:").append(this.getReceiverAddress_id()).append(";")
        .append("cr:").append(this.getContractor_id()).append(";")
      ;
      return sb.toString();
    }

    @Override
    public int hashCode() {
      return this.toString().hashCode();
    }

    @Override
    public boolean equals(Object obj) {
      return this.hashCode() == obj.hashCode();
    }

    public Long getShipper_id() {
      return shipper_id;
    }
    public Long getShipperAddress_id() {
      return shipperAddress_id;
    }
    public Long getReceiver_id() {
      return receiver_id;
    }
    public Long getReceiverAddress_id() {
      return receiverAddress_id;
    }
    public Long getContractor_id() {
      return contractor_id;
    }
  }

  private class MhDocSubAggregator extends MhDocAggregator {
    private Long contract_id;

    public MhDocSubAggregator(MultipurposeHaulLog leverage) {
      super(leverage);
      this.contract_id = leverage.contract_id;
      if (this.contract_id != null) {
        ContractEntity contract = entityManager.find(ContractEntity.class, this.contract_id);
        if (contract != null && contract.getView().getRootContract() != null) {
          this.contract_id = contract.getView().getRootContract().getId();
        }
      }
    }

    @Override
    public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("sh:").append(this.getShipper_id()).append(";")
        .append("sa:").append(this.getShipperAddress_id()).append(";")
        .append("cr:").append(this.getContract_id()).append(";")
        .append("ct:").append(this.contract_id).append(";")
      ;
      return sb.toString();
    }

    public Long getContract_id() {
      return contract_id;
    }
  }

  private class StDocAggregator {
    private Long shipper_id;
    private Long shipperAddress_id;
    private Long contractor_id;

    public StDocAggregator(StoringLog leverage) {
      this.shipper_id = leverage.shipper_id;
      this.shipperAddress_id = leverage.shipperAddress_id;
      this.contractor_id = leverage.contractor_id;
    }

    @Override
    public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("sh:").append(this.getShipper_id()).append(";")
        .append("sa:").append(this.getShipperAddress_id()).append(";")
        .append("cr:").append(this.getContractor_id()).append(";")
      ;
      return sb.toString();
    }

    @Override
    public int hashCode() {
      return this.toString().hashCode();
    }

    @Override
    public boolean equals(Object obj) {
      return this.hashCode() == obj.hashCode();
    }

    public Long getShipper_id() {
      return shipper_id;
    }
    public Long getShipperAddress_id() {
      return shipperAddress_id;
    }
    public Long getContractor_id() {
      return contractor_id;
    }
  }

  private class StDocSubAggregator extends StDocAggregator {
    private Long contract_id;

    public StDocSubAggregator(StoringLog leverage) {
      super(leverage);
      this.contract_id = leverage.contract_id;
      if (this.contract_id != null) {
        ContractEntity contract = entityManager.find(ContractEntity.class, this.contract_id);
        if (contract != null && contract.getView().getRootContract() != null) {
          this.contract_id = contract.getView().getRootContract().getId();
        }
      }
    }

    @Override
    public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("sh:").append(this.getShipper_id()).append(";")
        .append("sa:").append(this.getShipperAddress_id()).append(";")
        .append("cr:").append(this.getContract_id()).append(";")
        .append("ct:").append(this.contract_id).append(";")
      ;
      return sb.toString();
    }

    public Long getContract_id() {
      return contract_id;
    }
  }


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
      throw new ApplicationException("Логистическая заявка не должна быть пустой.");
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

      ItemLog item = new ItemLog();
      item.itemtype_id = itemtypeId;
      item.itemplanninggroup_id = itemplanninggroupId;
      item.iteminventorygroup_id = iteminventorygroupId;
      item.unitmeasure_id = umId;
      setItemExternalCols(leverage, item); // Заполним значения атрибутов ItemLogistic из соответствующих атрибутов JobLeverage
      item.name = routeRevisionServiceLogistic.calcLeverageName(item);
      MetaEntityField mefItem = MetaEntityField.getFieldMeta(ItemLog.class, "logisticClassification_id");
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
      RouteRevisionLog routeRevision = new RouteRevisionLog();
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
    PrimaryDemandEntity pd = jc.getPrimarydemand();
    Long pdId = pd != null ? pd.getId() : null;
    // Удалить услуги плеча
    List<JobComponentLogisticEntity> jcServicelList = entityManager
      .createQuery("select e from JobComponentLogisticEntity e " +
        "where e.jobcomponent.parentJobComponent.id = :jcId and e.extensionType = :extType", JobComponentLogisticEntity.class)
      .setParameter("jcId", leverage.id)
      .setParameter("extType", JobComponentLogisticEntity.EXTENSION_TYPE.SERVICE)
      .getResultList();
    for (JobComponentLogisticEntity jcServiceExt : jcServicelList) {
      JobComponentEntity jcService = jcServiceExt.getJobcomponent();
      entityManager.remove(jcServiceExt);
      entityManager.remove(jcService);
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
    // В логистической заявке при удалении всех плеч убрать значение атрибута Маршрут
    boolean leverageExists = entityManager
      .createQuery("select e.id from JobComponentEntity e " +
        "where e.bomLevel > 1 and e.primarydemand.id = :pdId", Long.class)
      .setParameter("pdId", pdId)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    if (!leverageExists && pd.getRouterevision() != null) {
      pd.setRoute(null);
      pd.setRouterevision(null);
    }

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
      //ВНИМАНИЕ! Услуги плеча будут удалены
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
        js.setProductionTime(leverage.production_time != null ? leverage.production_time : BigDecimal.ZERO);
      }
      if (!Objects.equals(leverage.date_promised_end, dbLeverage.date_promised_end)) {
        js.setDatePromisedEnd(leverage.date_promised_end);
      }
      if (!Objects.equals(leverage.foreman_id, dbLeverage.foreman_id)) {
        MlmNodeEntity mlmNode = getMlmNodeByForeman(leverage.foreman_id);
        if (mlmNode != null) {
          js.setMlmNode(mlmNode);
          jc.setFirstJobStepMlmNode(mlmNode);
          jc.setLastJobStepMlmNode(mlmNode);
        }
      }
      if (leverage.status_id != null && !Objects.equals(leverage.status_id, dbLeverage.status_id)) {
        StatusEntity status = entityManager.find(StatusEntity.class, leverage.status_id);
        if (status != null) {
          js.setStatus(status);
        }
        logisticsOrderService.changeWorkflowStepByLeveragesStatus(leverage.primarydemand_id); // Изменить шаг РП заявки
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
    fillJobComponentLogistic(leverage, jcExt);

    ItemLog item = StormEntity.findByID(ItemLog.class, leverage.item_id);
    setItemExternalCols(leverage, item); // Заполним значения атрибутов ItemLogistic из соответствующих атрибутов JobLeverage
    res = item.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }
    return jobComponentId;
  }

  private void fillJobComponentLogistic(JobLeverage leverage, JobComponentLogisticEntity jcExt) {
    jcExt.setForeman(leverage.foreman_id != null ? entityManager.getReference(EmployeeEntity.class, leverage.foreman_id) : null);
    jcExt.setContractor(leverage.contractor_id != null ? entityManager.getReference(ContractorEntity.class, leverage.contractor_id) : null);
    jcExt.setContract(leverage.contract_id != null ? entityManager.getReference(ContractEntity.class, leverage.contract_id) : null);
    jcExt.setTransportationType(leverage.transportationType_id != null ? entityManager.getReference(TransportationTypeEntity.class, leverage.transportationType_id) : null);
    jcExt.setShipperContact(leverage.shipperContact_id != null ? entityManager.getReference(ContractorContactEntity.class, leverage.shipperContact_id) : null);
    jcExt.setReceiverContact(leverage.receiverContact_id != null ? entityManager.getReference(ContractorContactEntity.class, leverage.receiverContact_id) : null);
    jcExt.setContractorContact(leverage.contractorContact_id != null ? entityManager.getReference(ContractorContactEntity.class, leverage.contractorContact_id) : null);
    jcExt.setContractorNotification(leverage.contractorNotification);
    jcExt.setDocumentsReceived(leverage.documentsReceived);
    jcExt.setDocument(leverage.document_id != null ? entityManager.getReference(LeverageDocumentEntity.class, leverage.document_id) : null);
    jcExt.setStockNode(leverage.stockNode_id != null ? entityManager.getReference(StockNodeEntity.class, leverage.stockNode_id) : null);
    jcExt.setReceiptDocuments(leverage.receiptDocuments);
    jcExt.setIssueDocuments(leverage.issueDocuments);
    jcExt.setDocumentReceipt(leverage.documentReceipt);
    jcExt.setDateDocumentReceipt(leverage.dateDocumentReceipt);
    jcExt.setDocumentIssue(leverage.documentIssue);
    jcExt.setDateDocumentIssue(leverage.dateDocumentIssue);
    jcExt.setDescription(leverage.description);
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void createTransportationDocuments(List<TransportationLog> models, UserBase usr) {
    if (models == null || models.isEmpty()) {
      return;
    }
    // Правила консолидации:
    // У плеч должны совпадать контрагент-грузоотправитель, адрес отгрузки, контрагент-грузополучатель, адрес доставки,
    // вид транспорта, исполнитель и контракт (либо у плеча атрибуты исполнитель и контракт не заполнены).
    // Плечи с пустыми атрибутами исполнитель/контракт консолидируются с плечом с заполненными атрибутами с самой ранней ПД начала.
    // Контракты, указанные в плечах должны совпадать, или плечи должны иметь одинаковое значение атрибута "Головной контракт",
    // или один из договоров в плечах является Головным контрактом к договорам в остальных плечах,
    // или у как минимум у одного плеча контракт с Исполнителем указан, а в остальных контракт не указан.
    // Если консолидированы плечи с разными контрактами, в ДИ в таком случае прописывать "Головной контракт".
    models.parallelStream()
      .filter(l -> {
        if (l.status_id != null) {
          StatusEntity status = entityManager.find(StatusEntity.class, l.status_id);
          return status == null || !status.getIsApproving();
        } else {
          return true ;
        }
      })
      .findAny().ifPresent(l -> {
        throw new ApplicationException(LangRU.get(ERR_LEVERAGE_STATUS));
      });
    Map<TrDocAggregator, List<TransportationLog>> mapDocAggregator = models.stream()
      .filter(l -> l.document_id == null)
      .filter(l -> l.logisticsorder_id != null)
      .filter(l -> {
        LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, l.logisticsorder_id);
        return lo != null && lo.getStatus() != null && (lo.getStatus().getIsApproving() || lo.getStatus().getIsProcessing());
      })
      .filter(l -> l.status_id != null)
      .filter(l -> {
        StatusEntity status = entityManager.find(StatusEntity.class, l.status_id);
        return status != null && status.getIsApproving();
      })
      .collect(Collectors.groupingBy(TrDocAggregator::new));
    if (mapDocAggregator.isEmpty()) {
      return;
    }

//TODO вернуть после настройки матрицы статусов    Long docInitStatusId = stService.getInitStatusId(StatusAllowedTransportationDocument.class, usr);
    Long docInitStatusId = StormCache.findIDByStr(Status.class, Status.APPROVED);
    if (docInitStatusId == null) {
      throw new ApplicationException("Для документов исполнения не настроена матрица допустимых переходов статусов.");
    }
    Long lvStatusId = stService.getApprovedStatusId(StatusAllowedJobStepLog.class, usr);
    StatusEntity lvStatus = null;
    if (lvStatusId != null) {
      lvStatus = entityManager.find(StatusEntity.class, lvStatusId);
    }

    Long workflowId = wfService.getDefaultWorkflow(TransportationDocument.class);

    for (TrDocAggregator docAggregator : mapDocAggregator.keySet()) {
      List<TransportationLog> leverageList = mapDocAggregator.get(docAggregator);

      BigDecimal temperatureMax = leverageList.stream()
        .map(l -> entityManager.find(LogisticsOrderEntity.class, l.logisticsorder_id))
        .map(LogisticsOrderEntity::getTemperatureMax).filter(Objects::nonNull)
        .min(BigDecimal::compareTo).orElse(null);
      BigDecimal temperatureMin = leverageList.stream()
        .map(l -> entityManager.find(LogisticsOrderEntity.class, l.logisticsorder_id))
        .map(LogisticsOrderEntity::getTemperatureMin).filter(Objects::nonNull)
        .max(BigDecimal::compareTo).orElse(null);
      if (temperatureMax != null && temperatureMin != null && temperatureMin.compareTo(temperatureMax) > 0) {
        throw new ApplicationException("Создание документа исполнения невозможно из-за несовместимых условий температурного контроля в заявках.");
      }

      List<Long> contracts = leverageList.stream().map(l -> l.contract_id).filter(Objects::nonNull).distinct().collect(Collectors.toList());
      List<Long> contractors = leverageList.stream().map(l -> l.contractor_id).filter(Objects::nonNull).distinct().collect(Collectors.toList());
      List<Long> contractorContacts = leverageList.stream().map(l -> l.contractorContact_id).filter(Objects::nonNull).distinct().collect(Collectors.toList());
      TransportationLog leverage0 = leverageList.get(0);

      TransportationDocument doc = new TransportationDocument();
      doc.transportationType_id = docAggregator.getTransportationType_id();
      doc.shipper_id = docAggregator.getShipper_id();
      doc.shipperAddress_id = docAggregator.getShipperAddress_id();
      doc.shipperContact_id = leverage0.shipperContact_id;
      doc.receiver_id = docAggregator.getReceiver_id();
      doc.receiverAddress_id = docAggregator.getReceiverAddress_id();
      doc.receiverContact_id = leverage0.receiverContact_id;
      doc.contractor_id = contractors.size() == 1 ? contractors.get(0) : null;
      doc.contract_id = contracts.size() == 1 ? contracts.get(0) : null;
      doc.contractorContact_id = contractorContacts.size() == 1 ? contractorContacts.get(0) : null;
      doc.contractorNotification = leverage0.contractorNotification;
      doc.foreman_id = leverage0.foreman_id;
      doc.documentsReceived = leverage0.documentsReceived;
      doc.status_id = docInitStatusId;
      if (workflowId != null) {
        doc.workflowStep_workflow_id = workflowId;
        doc.workflowStep_id = wfService.getFirstStep(workflowId);
      }
      StormResult res = doc.save(usr, false, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }

      TransportationDocumentEntity document = entityManager.find(TransportationDocumentEntity.class, doc.id);

      for (TransportationLog leverage : leverageList) {
        assert leverage.jobComponentLogistic_id != null;
        JobComponentLogisticEntity jcl = entityManager.find(JobComponentLogisticEntity.class, leverage.jobComponentLogistic_id);
        if (jcl != null) {
          jcl.setDocument(document);
          jcl.setContractor(null);
          jcl.setContract(null);
          jcl.setContractorContact(null);
          if (doc.contractor_id != null) {
            jcl.setContractor(entityManager.getReference(ContractorEntity.class, doc.contractor_id));
          }
          if (doc.contract_id != null) {
            jcl.setContract(entityManager.getReference(ContractEntity.class, doc.contract_id));
          }
          if (doc.contractorContact_id != null) {
            jcl.setContractorContact(entityManager.getReference(ContractorContactEntity.class, doc.contractorContact_id));
          }
        }
        if (lvStatus != null &&
          jcl.getJobcomponent().getJobSteps() != null && !jcl.getJobcomponent().getJobSteps().isEmpty()) {
          JobStepEntity js = jcl.getJobcomponent().getJobSteps().get(0);
          js.setStatus(lvStatus);
        }
        logisticsOrderService.changeWorkflowStepByLeveragesStatus(leverage.logisticsorder_id); // Изменить шаг РП заявки
      }
      // Заполнение тарных мест из заявок
      List<Long> loIds = leverageList.stream()
        .map(l -> l.logisticsorder_id).filter(Objects::nonNull)
        .distinct().collect(Collectors.toList());
      List<LogisticsOrderPackages> pckList = asList(LogisticsOrderPackages.class, null, "",
        new Search().in("!logisticsorder_id", loIds));
      for (LogisticsOrderPackages loPck : pckList) {
        LeverageDocumentPackage docPck = copyEntity(loPck, new LeverageDocumentPackage(), mef -> true);
        docPck.document_id = doc.id;
        docPck.logisticsorderPackage_id = loPck.id;
        docPck.number = null;
        res = docPck.save(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }

/*TODO удалить после УСПЕШНОГО тестирования #15652#note-144

      Map<TrDocSubAggregator, List<TransportationLog>> mapDocSubAggregator = mapDocAggregator.get(docAggregator).stream().collect(Collectors.groupingBy(TrDocSubAggregator::new));
      List<TrDocSubAggregator> listDocSubAggregatorKeys = mapDocSubAggregator.keySet().stream()
        .sorted(Comparator
          .comparing(agg -> ((TrDocSubAggregator) agg).getContractor_id() == null)
          .thenComparing(agg -> ((TrDocSubAggregator) agg).getContract_id() == null)
          .thenComparing(agg -> mapDocSubAggregator.get(agg).stream()
              .map(s -> s.dateStart).filter(Objects::nonNull).min(LocalDateTime::compareTo).orElse(null),
            Comparator.nullsLast(Comparator.naturalOrder()))
        )
        .collect(Collectors.toList());
      for (TrDocSubAggregator docSubAggregator : listDocSubAggregatorKeys) {
//        List<TransportationLog> leverageList = mapDocAggregator.get(docAggregator);
//        if (leverageList.isEmpty()) { //из этого ДИ уже забрали все плечи с пустыми атрибутами исполнитель/контракт
//          continue;
//        }
        List<TransportationLog> leverageList = mapDocSubAggregator.get(docSubAggregator);
        if (leverageList.isEmpty()) {
          continue;
        }
        // Заберем в этот ДИ плечи с пустыми атрибутами исполнитель/контракт
        if (docSubAggregator.getContract_id() != null) {
          listDocSubAggregatorKeys.stream()
            .filter(agg -> agg.getContractor_id() == null && agg.getContract_id() == null)
            .forEach(agg -> {
              List<TransportationLog> lst = mapDocSubAggregator.get(agg);
              leverageList.addAll(lst);
              lst.clear();
            });
        }
        if (docSubAggregator.getContractor_id() != null) {
          listDocSubAggregatorKeys.stream()
            .filter(agg -> docSubAggregator.getContractor_id().equals(agg.getContractor_id()) && agg.getContract_id() == null)
            .forEach(agg -> {
              List<TransportationLog> lst = mapDocSubAggregator.get(agg);
              leverageList.addAll(lst);
              lst.clear();
            });
        }

        BigDecimal temperatureMax = leverageList.stream()
          .map(l -> entityManager.find(LogisticsOrderEntity.class, l.logisticsorder_id))
          .map(LogisticsOrderEntity::getTemperatureMax).filter(Objects::nonNull)
          .min(BigDecimal::compareTo).orElse(null);
        BigDecimal temperatureMin = leverageList.stream()
          .map(l -> entityManager.find(LogisticsOrderEntity.class, l.logisticsorder_id))
          .map(LogisticsOrderEntity::getTemperatureMin).filter(Objects::nonNull)
          .max(BigDecimal::compareTo).orElse(null);
        if (temperatureMax != null && temperatureMin != null && temperatureMin.compareTo(temperatureMax) > 0) {
          throw new ApplicationException("Создание документа исполнения невозможно из-за несовместимых условий температурного контроля в заявках.");
        }

        long cntContracts = leverageList.stream().map(l -> l.contract_id).filter(Objects::nonNull).distinct().count();
        TransportationLog leverage0 = leverageList.get(0);

        TransportationDocument doc = new TransportationDocument();
        doc.transportationType_id = docSubAggregator.getTransportationType_id();
        doc.shipper_id = docSubAggregator.getShipper_id();
        doc.shipperAddress_id = docSubAggregator.getShipperAddress_id();
        doc.shipperContact_id = leverage0.shipperContact_id;
        doc.receiver_id = docSubAggregator.getReceiver_id();
        doc.receiverAddress_id = docSubAggregator.getReceiverAddress_id();
        doc.receiverContact_id = leverage0.receiverContact_id;
        doc.contractor_id = docSubAggregator.getContractor_id();
        doc.contract_id = cntContracts == 1 ? leverage0.contract_id : docSubAggregator.getContract_id();
        doc.contractorContact_id = leverage0.contractorContact_id;
        doc.contractorNotification = leverage0.contractorNotification;
        doc.foreman_id = leverage0.foreman_id;
        doc.documentsReceived = leverage0.documentsReceived;
        doc.status_id = docInitStatusId;
        if (workflowId != null) {
          doc.workflowStep_workflow_id = workflowId;
          doc.workflowStep_id = wfService.getFirstStep(workflowId);
        }
        StormResult res = doc.save(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }

        TransportationDocumentEntity document = entityManager.find(TransportationDocumentEntity.class, doc.id);

        for (TransportationLog leverage : leverageList) {
          assert leverage.jobComponentLogistic_id != null;
          JobComponentLogisticEntity jcl = entityManager.find(JobComponentLogisticEntity.class, leverage.jobComponentLogistic_id);
          if (jcl != null) {
            jcl.setDocument(document);
            if (jcl.getContractor() == null && docSubAggregator.contractor_id != null) {
              ContractorEntity contractor = entityManager.find(ContractorEntity.class, docSubAggregator.contractor_id);
              jcl.setContractor(contractor);
            }
            if (jcl.getContract() == null && docSubAggregator.contract_id != null) {
              ContractEntity contract = entityManager.find(ContractEntity.class, docSubAggregator.contract_id);
              jcl.setContract(contract);
            }
          }
          if (lvStatus != null &&
            jcl.getJobcomponent().getJobSteps() != null && !jcl.getJobcomponent().getJobSteps().isEmpty()) {
            JobStepEntity js = jcl.getJobcomponent().getJobSteps().get(0);
            js.setStatus(lvStatus);
          }
          logisticsOrderService.changeWorkflowStepByLeveragesStatus(leverage.logisticsorder_id); // Изменить шаг РП заявки
        }
        // Заполнение тарных мест из заявок
        List<Long> loIds = leverageList.stream()
          .map(l -> l.logisticsorder_id).filter(Objects::nonNull)
          .distinct().collect(Collectors.toList());
        List<LogisticsOrderPackages> pckList = StormEntity.asList(LogisticsOrderPackages.class, null, "",
          new Search().in("!logisticsorder_id", loIds));
        for (LogisticsOrderPackages loPck : pckList) {
          LeverageDocumentPackage docPck = copyEntity(loPck, new LeverageDocumentPackage(), mef -> true);
          docPck.document_id = doc.id;
          docPck.logisticsorderPackage_id = loPck.id;
          docPck.number = null;
          res = docPck.save(usr, false, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
      }
*/
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void consolidateTransportationDocuments(Long documentId, List<Long> documentIds, UserBase usr) {
    if (ScmoTools.isEmptyId(documentId) || documentIds == null) {
      return;
    }
    StormResult res;
    TransportationDocumentEntity baseDoc = entityManager.find(TransportationDocumentEntity.class, documentId);
    if (baseDoc == null || baseDoc.getStatus() == null ||
      (!baseDoc.getStatus().getIsApproved() && !baseDoc.getStatus().getIsProcessing())) {
      throw new ApplicationException(String.format("Статус %s выбранного документа %s не соответствует правилам консолидации.",
        baseDoc != null && baseDoc.getStatus() != null ? baseDoc.getStatus().getStormSingleString() : STR_EMPTY,
        baseDoc != null ? baseDoc.getCode() : STR_EMPTY));
    }
    Map<Long, TransportationDocumentEntity> docMap = entityManager
      .createQuery("select e from TransportationDocumentEntity e where e.id in (:ids)", TransportationDocumentEntity.class)
      .setParameter("ids", documentIds)
      .getResultStream().collect(Collectors.toMap(TransportationDocumentEntity::getId, Function.identity()));
    List<Long> docIds = documentIds.stream()
      .filter(id -> !documentId.equals(id))
      .filter(id -> {
        TransportationDocumentEntity doc = docMap.get(id);
        return doc != null && doc.getStatus() != null &&
          (doc.getStatus().getIsApproved() || doc.getStatus().getIsProcessing());
      })
      .collect(Collectors.toList());
    if (docIds.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не проведена, нет ни одного документа исполнения, подпадающего под правила консолидации.");
      return;
    }
    List<JobLeverage> leverages = StormEntity.asStream(JobLeverage.class, usr, "",
        new Search().in("document_id", docIds))
      .filter(l -> Objects.equals(l.shipper_id, baseDoc.getShipper() != null ? baseDoc.getShipper().getId() : null))
      .filter(l -> Objects.equals(l.shipperAddress_id, baseDoc.getShipperAddress() != null ? baseDoc.getShipperAddress().getId() : null))
      .filter(l -> Objects.equals(l.receiver_id, baseDoc.getReceiver() != null ? baseDoc.getReceiver().getId() : null))
      .filter(l -> Objects.equals(l.receiverAddress_id, baseDoc.getReceiverAddress() != null ? baseDoc.getReceiverAddress().getId() : null))
      .filter(l -> Objects.equals(l.transportationType_id, baseDoc.getTransportationType() != null ? baseDoc.getTransportationType().getId() : null))
/*TODO удалить после УСПЕШНОГО тестирования #15652#note-144

      .filter(l -> Objects.equals(l.contractor_id, baseDoc.getContractor() != null ? baseDoc.getContractor().getId() : null))
      .filter(l -> {
          if (l.contract_id == null || baseDoc.getContract() == null || l.contract_id.equals(baseDoc.getContract().getId())) {
            return true;
          }
          ContractEntity contract = entityManager.find(ContractEntity.class, l.contract_id);
          return Objects.equals(contract.getView().getRootContract(), baseDoc.getContract().getView().getRootContract());
        }
      )
*/
      .collect(Collectors.toList());
    if (leverages.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не проведена, нет ни одного документа исполнения, подпадающего под правила консолидации.");
      return;
    }
/*TODO удалить после УСПЕШНОГО тестирования #15652#note-144

    // Группируем плечи кандидаты на перенос по головному контракту
    Map<Long, List<JobLeverage>> leverageMap = leverages.stream()
      .collect(Collectors.groupingBy(l -> {
        if (l.contract_id == null) {
          return EMPTY_ID;
        }
        ContractEntity contract = entityManager.find(ContractEntity.class, l.contract_id);
        return contract.getView().getRootContract() != null ? contract.getView().getRootContract().getId() : l.contract_id; //getRootContract() не д.б. NULL
      }));

    StormResult res;
    Long contractorId = baseDoc.getContractor() != null ? baseDoc.getContractor().getId() : null;
    Long contractId = baseDoc.getContract() != null ? baseDoc.getContract().getId() : null;
    if (contractId == null) {
      // Возьмем головной контракт по которому больше плеч
      Optional<Map.Entry<Long, List<JobLeverage>>> contractToDoc = leverageMap.entrySet().stream()
        .filter(entry -> !EMPTY_ID.equals(entry.getKey()))
        .max(Comparator.comparingInt(entry -> entry.getValue().size()));
      if (contractToDoc.isPresent()) {
        contractId = contractToDoc.get().getKey();
        if (contractorId == null) {
          ContractEntity contract = entityManager.find(ContractEntity.class, contractId);
          contractorId = contract.getContractor() != null ? contract.getContractor().getId() : null;
        }
      }
    } else {
      ContractEntity contract = entityManager.find(ContractEntity.class, contractId);
      contractId = contract.getView().getRootContract() != null ? contract.getView().getRootContract().getId() : contractId; //getRootContract() не д.б. NULL
      if (contractorId == null) {
        contractorId = contract.getContractor() != null ? contract.getContractor().getId() : null;
      }
    }

    // При необходимости обновим базовый документ
    if (leverageMap.containsKey(contractId)) {
      List<Long> contracts = leverageMap.get(contractId).stream()
        .map(l -> l.contract_id)
        .distinct().collect(Collectors.toList());
      if (contracts.size() == 1) {
        Long lContractId = contracts.get(0);
        if (Objects.equals(lContractId, baseDoc.getContract().getId())) {
          contractId = lContractId; //если во всех консолидируемых плечах контракт совпадает с документом, то в документе контракт не меняем
        }
      }
    } else { //если в консолидируемых плечах контракт пустой, то в документе контракт не меняем
      contractId = baseDoc.getContract().getId();
    }
    if (!Objects.equals(contractId, baseDoc.getContract().getId())) {
      TransportationDocument doc = findByID(TransportationDocument.class, documentId);
      doc.contract_id = contractId;
      doc.contractor_id = contractorId;
      res = doc.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    // Плечи для переноса
    leverages = leverageMap.containsKey(contractId) ? leverageMap.get(contractId) : new ArrayList<>();
    if (leverageMap.containsKey(EMPTY_ID)) {
      leverages.addAll(leverageMap.get(EMPTY_ID));
    }
*/
    // Перенос строк в базовый документ
    docIds = leverages.stream().map(l -> l.document_id).distinct().collect(Collectors.toList());
    List<Long> unprocessedDocIds = new ArrayList<>(documentIds);
    unprocessedDocIds.remove(documentId);
    unprocessedDocIds.removeAll(docIds);
    // Определим требуемый статус плеча по существующим плечам базового документа
    // TODO использовать более надежный способ определения статуса плеч через шаг документа,
    //  либо менять статусы плеч через откат-накат шагов документа
    List<JobStepEntity> jsOldList = entityManager
      .createQuery("select e.firstJobstep from TransportationLogViewEntity e " +
        "where e.document.id = :id and e.firstJobstep is not null", JobStepEntity.class)
      .setParameter("id", documentId)
      .getResultList();
    StatusEntity toStatus = jsOldList.stream().map(JobStepEntity::getStatus).filter(Objects::nonNull).findAny().orElse(null);
    LocalDateTime datePromisedEnd = jsOldList.stream().map(JobStepEntity::getDatePromisedEnd).filter(Objects::nonNull).findAny().orElse(null);
    for (JobLeverage leverage : leverages) {
      leverage.document_id = documentId;
      leverage.contract_id = baseDoc.getContract() != null ? baseDoc.getContract().getId() : null;
      leverage.contractor_id = baseDoc.getContractor() != null ? baseDoc.getContractor().getId() : null;
      leverage.contractorContact_id = baseDoc.getContractorContact() != null ? baseDoc.getContractorContact().getId() : null;
/*TODO удалить после УСПЕШНОГО тестирования #15652#note-144

      leverage.contract_id = ScmoTools.coalesce(leverage.contract_id, contractId);
      leverage.contractor_id = ScmoTools.coalesce(leverage.contractor_id, contractorId);
*/
      res = leverage.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
    // Привести статус плеч в соответствие с шагом документа
    List<Long> jcIds = leverages.stream().map(StormEntity::getId).collect(Collectors.toList());
    List<JobStepEntity> jsNewList = entityManager
      .createQuery("select e from JobStepEntity e where e.jobcomponent.id in (:ids)", JobStepEntity.class)
      .setParameter("ids", jcIds)
      .getResultList();
    for (JobStepEntity js : jsNewList) {
      if (toStatus != null) {
        js.setStatus(toStatus);
      }
      if (!Objects.equals(js.getDatePromisedEnd(), datePromisedEnd)) {
        js.setDatePromisedEnd(datePromisedEnd);
      }
    }
    // Вдруг не все строки из документов были перенесены
    List<LeverageDocumentEntity> wrongDocs = entityManager
      .createQuery("select distinct e.document from JobComponentLogisticEntity e where e.document.id in (:ids)", LeverageDocumentEntity.class)
      .setParameter("ids", docIds)
      .getResultList();
    if (!wrongDocs.isEmpty()) {
      throw new ApplicationException(String.format("Не все строки из документов %s подпадают под правила консолидации.",
        wrongDocs.stream()
          .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
          .sorted().collect(Collectors.joining(STR_COMMA_SPACE)))
      );
    }
    // Перенос услуг
    Map<Service2ContractEntity, LeverageDocumentServiceEntity> existingServices = entityManager
      .createQuery("select e from LeverageDocumentServiceEntity e where e.document.id = :id", LeverageDocumentServiceEntity.class)
      .setParameter("id", documentId)
      .getResultStream().collect(Collectors.toMap(LeverageDocumentServiceEntity::getService2Contract, Function.identity(), (f, s) -> f));
    List<LeverageDocumentServiceEntity> services = entityManager
      .createQuery("select e from LeverageDocumentServiceEntity e where e.document.id in (:ids)", LeverageDocumentServiceEntity.class)
      .setParameter("ids", docIds)
      .getResultList();
    for (LeverageDocumentServiceEntity service : services) {
      if (existingServices.containsKey(service.getService2Contract())) {
        entityManager.remove(service);
      } else {
        service.setDocument(baseDoc);
        if (service.getService2Contract().getUnitmeasure() != null && "166".equals(service.getService2Contract().getUnitmeasure().getCode())) {
          service.setQty(LeverageDocumentService.calcQty(documentId, entityManager));
        }
        existingServices.put(service.getService2Contract(), service);
      }
    }



    // Удаление документов c переносом тары
    int lastNumber = 1;
    if (!baseDoc.getLeverageDocumentPackages().isEmpty()) {
      lastNumber = baseDoc.getLeverageDocumentPackages().get(baseDoc.getLeverageDocumentPackages().size() - 1).getNumber() + 1;
    }
    for (Long docId : docIds) {
      // перенос тары
      TransportationDocumentEntity cDoc = entityManager.find(TransportationDocumentEntity.class, docId);
      for (LeverageDocumentPackageEntity lpd:cDoc.getLeverageDocumentPackages()) {
        lpd.setDocument(baseDoc);
        lpd.setNumber(lastNumber);
        lastNumber = lastNumber + 1;
      }
      StormCache.remove(TransportationDocument.class, docId);
      TransportationDocument doc = StormEntity.findByID(TransportationDocument.class, docId);
      res = doc.delete(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    if (unprocessedDocIds.isEmpty()) {
      usr.createMessage(UserMessageLevel.INFO, "Консолидация прошла успешно");
      return;
    }
    String docCodes = docIds.stream()
      .map(docMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    String msg = String.format("Документы %s были консолидированы.", docCodes);
    usr.createMessage(UserMessageLevel.INFO, msg);
    docCodes = unprocessedDocIds.stream()
      .map(docMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    msg = String.format("Документы %s не подпадают под правила консолидации.", docCodes);
    usr.createMessage(UserMessageLevel.WARN, msg);
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void createMultipurposeHaulDocuments(List<MultipurposeHaulLog> models, UserBase usr) {
    if (models == null || models.isEmpty()) {
      return;
    }
    // Правила консолидации:
    // У плеч должны совпадать контрагент-грузоотправитель, адрес отгрузки, контрагент-исполнитель.
    // Контракты, указанные в плечах должны совпадать, или плечи должны иметь одинаковое значение атрибута "Головной контракт",
    // или один из договоров в плечах является Головным контрактом к договорам в остальных плечах,
    // или у как минимум у одного плеча контракт с Исполнителем указан, а в остальных контракт не указан.
    // Плечи с пустыми атрибутами исполнитель/контракт консолидируются с плечом с заполненными атрибутами с самой ранней ПД начала.
    // Если консолидированы плечи с разными контрактами, в ДИ в таком случае прописывать "Головной контракт".
    Map<MhDocAggregator, List<MultipurposeHaulLog>> aggMap = models.stream()
      .filter(l -> l.document_id == null)
      .filter(l -> l.logisticsorder_id != null)
      .filter(l -> {
        LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, l.logisticsorder_id);
        return lo != null && lo.getStatus() != null && (lo.getStatus().getIsApproving() || lo.getStatus().getIsProcessing());
      })
      .filter(l -> l.status_id != null)
      .filter(l -> {
        StatusEntity status = entityManager.find(StatusEntity.class, l.status_id);
        return status != null && status.getIsApproving();
      })
      .collect(Collectors.groupingBy(MhDocAggregator::new));
    if (aggMap.isEmpty()) {
      return;
    }

//TODO вернуть после настройки матрицы статусов    Long docInitStatusId = stService.getInitStatusId(StatusAllowedMultipurposeHaulDocument.class, usr);
    Long docInitStatusId = StormCache.findIDByStr(Status.class, Status.APPROVED);
    if (docInitStatusId == null) {
      throw new ApplicationException("Для документов исполнения универсального плеча не настроена матрица допустимых переходов статусов.");
    }
    Long lvStatusId = stService.getApprovedStatusId(StatusAllowedJobStepLog.class, usr);
    StatusEntity lvStatus = null;
    if (lvStatusId != null) {
      lvStatus = entityManager.find(StatusEntity.class, lvStatusId);
    }

    Long workflowId = wfService.getDefaultWorkflow(MultipurposeHaulDocument.class);

    for (MhDocAggregator aggregator : aggMap.keySet()) {
      Map<MhDocSubAggregator, List<MultipurposeHaulLog>> aggSubMap = aggMap.get(aggregator).stream()
        .collect(Collectors.groupingBy(MhDocSubAggregator::new));
      List<MhDocSubAggregator> subAggs = aggSubMap.keySet().stream()
        .sorted(Comparator
          .comparing(agg -> ((MhDocSubAggregator) agg).getContractor_id() == null)
          .thenComparing(agg -> ((MhDocSubAggregator) agg).getContract_id() == null)
          .thenComparing(agg -> aggSubMap.get(agg).stream()
              .map(s -> s.dateStart).filter(Objects::nonNull).min(LocalDateTime::compareTo).orElse(null),
            Comparator.nullsLast(Comparator.naturalOrder()))
        )
        .collect(Collectors.toList());
      for (MhDocSubAggregator subAggregator : subAggs) {
        List<MultipurposeHaulLog> leverageList = aggMap.get(aggregator);
        if (leverageList.isEmpty()) { //из этого ДИ уже забрали все плечи с пустым атрибутом контракт
          continue;
        }
        // Заберем в этот ДИ плечи с пустым атрибутом контракт
        if (subAggregator.getContract_id() != null) {
          subAggs.stream()
            .filter(agg -> agg.getContract_id() == null)
            .forEach(agg -> {
              List<MultipurposeHaulLog> lst = aggSubMap.get(agg);
              leverageList.addAll(lst);
              lst.clear();
            });
        }

        long cntContracts = leverageList.stream().map(l -> l.contract_id).filter(Objects::nonNull).distinct().count();
        MultipurposeHaulLog leverage0 = leverageList.get(0);

        MultipurposeHaulDocument doc = new MultipurposeHaulDocument();
        doc.shipper_id = subAggregator.getShipper_id();
        doc.shipperAddress_id = subAggregator.getShipperAddress_id();
        /**
         * По настоянию Георгия добавлено заполнение receiver_id, receiverAddress_id.
         * */
        doc.receiver_id = subAggregator.getReceiver_id();
        doc.receiverAddress_id = subAggregator.getReceiverAddress_id();
        doc.contractor_id = subAggregator.getContractor_id();
        doc.contract_id = cntContracts == 1 ? leverage0.contract_id : subAggregator.getContract_id();
        doc.contractorContact_id = leverage0.contractorContact_id;
        doc.foreman_id = leverage0.foreman_id;
        doc.documentsReceived = leverage0.documentsReceived;
        doc.status_id = docInitStatusId;
        if (workflowId != null) {
          doc.workflowStep_workflow_id = workflowId;
          doc.workflowStep_id = wfService.getFirstStep(workflowId);
        }
        StormResult res = doc.save(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }

        MultipurposeHaulDocumentEntity document = entityManager.find(MultipurposeHaulDocumentEntity.class, doc.id);

        for (MultipurposeHaulLog leverage : leverageList) {
          assert leverage.jobComponentLogistic_id != null;
          JobComponentLogisticEntity jcl = entityManager.find(JobComponentLogisticEntity.class, leverage.jobComponentLogistic_id);
          if (jcl != null) {
            jcl.setDocument(document);
            if (jcl.getContract() == null && subAggregator.contract_id != null) {
              ContractEntity contract = entityManager.find(ContractEntity.class, subAggregator.contract_id);
              jcl.setContract(contract);
            }
          }
          List<JobStepEntity> listJobStepEntity = jcl.getJobcomponent().getJobSteps();
          if (lvStatus != null && listJobStepEntity != null && !listJobStepEntity.isEmpty()) {
            JobStepEntity js = listJobStepEntity.get(0);
            js.setStatus(lvStatus);
          }
          logisticsOrderService.changeWorkflowStepByLeveragesStatus(leverage.logisticsorder_id); // Изменить шаг РП заявки
        }
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void consolidateMultipurposeHaulDocuments(Long documentId, List<Long> documentIds, UserBase usr) {
    if (ScmoTools.isEmptyId(documentId) || documentIds == null) {
      return;
    }
    MultipurposeHaulDocumentEntity baseDoc = entityManager.find(MultipurposeHaulDocumentEntity.class, documentId);
    if (baseDoc == null || baseDoc.getStatus() == null ||
      (!baseDoc.getStatus().getIsApproved() && !baseDoc.getStatus().getIsProcessing())) {
      throw new ApplicationException(String.format("Статус %s выбранного документа %s не соответствует правилам консолидации.",
        baseDoc != null && baseDoc.getStatus() != null ? baseDoc.getStatus().getStormSingleString() : STR_EMPTY,
        baseDoc != null ? baseDoc.getCode() : STR_EMPTY));
    }
    Map<Long, MultipurposeHaulDocumentEntity> docMap = entityManager
      .createQuery("select e from MultipurposeHaulDocumentEntity e where e.id in (:ids)", MultipurposeHaulDocumentEntity.class)
      .setParameter("ids", documentIds)
      .getResultStream().collect(Collectors.toMap(MultipurposeHaulDocumentEntity::getId, Function.identity()));
    List<Long> docIds = documentIds.stream()
      .filter(id -> !documentId.equals(id))
      .filter(id -> {
        MultipurposeHaulDocumentEntity doc = docMap.get(id);
        return doc != null && doc.getStatus() != null &&
          (doc.getStatus().getIsApproved() || doc.getStatus().getIsProcessing());
      })
      .collect(Collectors.toList());
    if (docIds.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не проведена, нет ни одного документа исполнения, подпадающего под правила консолидации.");
      return;
    }
    List<JobLeverage> leverages = StormEntity.asStream(JobLeverage.class, usr, "",
        new Search().in("document_id", docIds))
      .filter(l -> Objects.equals(l.receiver_id, baseDoc.getReceiver() != null ? baseDoc.getReceiver().getId() : null))
      .filter(l -> Objects.equals(l.receiverAddress_id, baseDoc.getReceiverAddress() != null ? baseDoc.getReceiverAddress().getId() : null))
      .filter(l -> Objects.equals(l.contractor_id, baseDoc.getContractor() != null ? baseDoc.getContractor().getId() : null))
      .filter(l -> {
          if (l.contract_id == null || baseDoc.getContract() == null || l.contract_id.equals(baseDoc.getContract().getId())) {
            return true;
          }
          ContractEntity contract = entityManager.find(ContractEntity.class, l.contract_id);
          return Objects.equals(contract.getView().getRootContract(), baseDoc.getContract().getView().getRootContract());
        }
      )
      .collect(Collectors.toList());
    if (leverages.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не проведена, нет ни одного документа исполнения, подпадающего под правила консолидации.");
      return;
    }
    // Группируем плечи кандидаты на перенос по головному контракту
    Map<Long, List<JobLeverage>> leverageMap = leverages.stream()
      .collect(Collectors.groupingBy(l -> {
        if (l.contract_id == null) {
          return EMPTY_ID;
        }
        ContractEntity contract = entityManager.find(ContractEntity.class, l.contract_id);
        return contract.getView().getRootContract() != null ? contract.getView().getRootContract().getId() : l.contract_id; //getRootContract() не д.б. NULL
      }));

    StormResult res;
    Long contractorId = baseDoc.getContractor() != null ? baseDoc.getContractor().getId() : null;
    Long contractId = baseDoc.getContract() != null ? baseDoc.getContract().getId() : null;
    if (contractId == null) {
      // Возьмем головной контракт по которому больше плеч
      Optional<Map.Entry<Long, List<JobLeverage>>> contractToDoc = leverageMap.entrySet().stream()
        .filter(entry -> !EMPTY_ID.equals(entry.getKey()))
        .max(Comparator.comparingInt(entry -> entry.getValue().size()));
      if (contractToDoc.isPresent()) {
        contractId = contractToDoc.get().getKey();
        if (contractorId == null) {
          ContractEntity contract = entityManager.find(ContractEntity.class, contractId);
          contractorId = contract.getContractor() != null ? contract.getContractor().getId() : null;
        }
      }
    } else {
      ContractEntity contract = entityManager.find(ContractEntity.class, contractId);
      contractId = contract.getView().getRootContract() != null ? contract.getView().getRootContract().getId() : contractId; //getRootContract() не д.б. NULL
      if (contractorId == null) {
        contractorId = contract.getContractor() != null ? contract.getContractor().getId() : null;
      }
    }

    // При необходимости обновим базовый документ
    if (leverageMap.containsKey(contractId)) {
      List<Long> contracts = leverageMap.get(contractId).stream()
        .map(l -> l.contract_id)
        .distinct().collect(Collectors.toList());
      if (contracts.size() == 1) {
        Long lContractId = contracts.get(0);
        if (Objects.equals(lContractId, baseDoc.getContract().getId())) {
          contractId = lContractId; //если во всех консолидируемых плечах контракт совпадает с документом, то в документе контракт не меняем
        }
      }
    } else { //если в консолидируемых плечах контракт пустой, то в документе контракт не меняем
      contractId = baseDoc.getContract().getId();
    }
    if (!Objects.equals(contractId, baseDoc.getContract().getId())) {
      MultipurposeHaulDocument doc = findByID(MultipurposeHaulDocument.class, documentId);
      doc.contract_id = contractId;
      doc.contractor_id = contractorId;
      res = doc.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    // Плечи для переноса
    leverages = leverageMap.containsKey(contractId) ? leverageMap.get(contractId) : new ArrayList<>();
    if (leverageMap.containsKey(EMPTY_ID)) {
      leverages.addAll(leverageMap.get(EMPTY_ID));
    }
    // Перенос строк в базовый документ
    docIds = leverages.stream().map(l -> l.document_id).distinct().collect(Collectors.toList());
    List<Long> unprocessedDocIds = new ArrayList<>(documentIds);
    unprocessedDocIds.remove(documentId);
    unprocessedDocIds.removeAll(docIds);
    // Определим требуемый статус плеча по существующим плечам базового документа
    // TODO использовать более надежный способ определения статуса плеч через шаг документа,
    //  либо менять статусы плеч через откат-накат шагов документа
    List<JobStepEntity> jsOldList = entityManager
      .createQuery("select e.firstJobstep from TransportationLogViewEntity e " +
        "where e.document.id = :id and e.firstJobstep is not null", JobStepEntity.class)
      .setParameter("id", documentId)
      .getResultList();
    StatusEntity toStatus = jsOldList.stream().map(JobStepEntity::getStatus).filter(Objects::nonNull).findAny().orElse(null);
    LocalDateTime datePromisedEnd = jsOldList.stream().map(JobStepEntity::getDatePromisedEnd).filter(Objects::nonNull).findAny().orElse(null);
    for (JobLeverage leverage : leverages) {
      leverage.document_id = documentId;
      leverage.contract_id = ScmoTools.coalesce(leverage.contract_id, contractId);
      leverage.contractor_id = ScmoTools.coalesce(leverage.contractor_id, contractorId);
      res = leverage.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
    // Привести статус плеч в соответствие с шагом документа
    List<Long> jcIds = leverages.stream().map(StormEntity::getId).collect(Collectors.toList());
    List<JobStepEntity> jsNewList = entityManager
      .createQuery("select e from JobStepEntity e where e.jobcomponent.id in (:ids)", JobStepEntity.class)
      .setParameter("ids", jcIds)
      .getResultList();
    for (JobStepEntity js : jsNewList) {
      if (toStatus != null) {
        js.setStatus(toStatus);
      }
      if (!Objects.equals(js.getDatePromisedEnd(), datePromisedEnd)) {
        js.setDatePromisedEnd(datePromisedEnd);
      }
    }
    // Вдруг не все строки из документов были перенесены
    List<LeverageDocumentEntity> wrongDocs = entityManager
      .createQuery("select distinct e.document from JobComponentLogisticEntity e where e.document.id in (:ids)", LeverageDocumentEntity.class)
      .setParameter("ids", docIds)
      .getResultList();
    if (!wrongDocs.isEmpty()) {
      throw new ApplicationException(String.format("Не все строки из документов %s подпадают под правила консолидации.",
        wrongDocs.stream()
          .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
          .sorted().collect(Collectors.joining(STR_COMMA_SPACE)))
      );
    }
    // Перенос услуг
    Map<Service2ContractEntity, LeverageDocumentServiceEntity> existingServices = entityManager
      .createQuery("select e from LeverageDocumentServiceEntity e where e.document.id = :id", LeverageDocumentServiceEntity.class)
      .setParameter("id", documentId)
      .getResultStream().collect(Collectors.toMap(LeverageDocumentServiceEntity::getService2Contract, Function.identity(), (f, s) -> f));
    List<LeverageDocumentServiceEntity> services = entityManager
      .createQuery("select e from LeverageDocumentServiceEntity e where e.document.id in (:ids)", LeverageDocumentServiceEntity.class)
      .setParameter("ids", docIds)
      .getResultList();
    for (LeverageDocumentServiceEntity service : services) {
      if (existingServices.containsKey(service.getService2Contract())) {
        entityManager.remove(service);
      } else {
        service.setDocument(baseDoc);
        if (service.getService2Contract().getUnitmeasure() != null && "166".equals(service.getService2Contract().getUnitmeasure().getCode())) {
          service.setQty(LeverageDocumentService.calcQty(documentId, entityManager));
        }
        existingServices.put(service.getService2Contract(), service);
      }
    }
    // Удаление документов
    for (Long docId : docIds) {
      StormCache.remove(MultipurposeHaulDocument.class, docId);
      MultipurposeHaulDocument doc = StormEntity.findByID(MultipurposeHaulDocument.class, docId);
      res = doc.delete(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    if (unprocessedDocIds.isEmpty()) {
      usr.createMessage(UserMessageLevel.INFO, "Консолидация прошла успешно");
      return;
    }
    String docCodes = docIds.stream()
      .map(docMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    String msg = String.format("Документы %s были консолидированы.", docCodes);
    usr.createMessage(UserMessageLevel.INFO, msg);
    docCodes = unprocessedDocIds.stream()
      .map(docMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    msg = String.format("Документы %s не подпадают под правила консолидации.", docCodes);
    usr.createMessage(UserMessageLevel.WARN, msg);
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void createStoringDocuments(List<StoringLog> models, UserBase usr) {
    if (models == null || models.isEmpty()) {
      return;
    }
    // Правила консолидации:
    // У плеч должны совпадать контрагент-грузоотправитель, адрес отгрузки, контрагент-исполнитель.
    // Контракты, указанные в плечах должны совпадать, или плечи должны иметь одинаковое значение атрибута "Головной контракт",
    // или один из договоров в плечах является Головным контрактом к договорам в остальных плечах,
    // или у как минимум у одного плеча контракт с Исполнителем указан, а в остальных контракт не указан.
    // Плечи с пустыми атрибутами исполнитель/контракт консолидируются с плечом с заполненными атрибутами с самой ранней ПД начала.
    // Если консолидированы плечи с разными контрактами, в ДИ в таком случае прописывать "Головной контракт".
    Map<StDocAggregator, List<StoringLog>> aggMap = models.stream()
      .filter(l -> l.document_id == null)
      .filter(l -> l.logisticsorder_id != null)
      .filter(l -> {
        LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, l.logisticsorder_id);
        return lo != null && lo.getStatus() != null && (lo.getStatus().getIsApproving() || lo.getStatus().getIsProcessing());
      })
      .filter(l -> l.status_id != null)
      .filter(l -> {
        StatusEntity status = entityManager.find(StatusEntity.class, l.status_id);
        return status != null && status.getIsApproving();
      })
      .collect(Collectors.groupingBy(StDocAggregator::new));
    if (aggMap.isEmpty()) {
      return;
    }

//TODO вернуть после настройки матрицы статусов    Long docInitStatusId = stService.getInitStatusId(StatusAllowedStoringDocument.class, usr);
    Long docInitStatusId = StormCache.findIDByStr(Status.class, Status.APPROVED);
    if (docInitStatusId == null) {
      throw new ApplicationException("Для документов исполнения хранения не настроена матрица допустимых переходов статусов.");
    }
    Long lvStatusId = stService.getApprovedStatusId(StatusAllowedJobStepLog.class, usr);
    StatusEntity lvStatus = null;
    if (lvStatusId != null) {
      lvStatus = entityManager.find(StatusEntity.class, lvStatusId);
    }

    Long workflowId = wfService.getDefaultWorkflow(StoringDocument.class);

    for (StDocAggregator aggregator : aggMap.keySet()) {
      Map<StDocSubAggregator, List<StoringLog>> aggSubMap = aggMap.get(aggregator).stream()
        .collect(Collectors.groupingBy(StDocSubAggregator::new));
      List<StDocSubAggregator> subAggs = aggSubMap.keySet().stream()
        .sorted(Comparator
          .comparing(agg -> ((StDocSubAggregator) agg).getContractor_id() == null)
          .thenComparing(agg -> ((StDocSubAggregator) agg).getContract_id() == null)
          .thenComparing(agg -> aggSubMap.get(agg).stream()
              .map(s -> s.dateStart).filter(Objects::nonNull).min(LocalDateTime::compareTo).orElse(null),
            Comparator.nullsLast(Comparator.naturalOrder()))
        )
        .collect(Collectors.toList());
      for (StDocSubAggregator subAggregator : subAggs) {
        List<StoringLog> leverageList = aggMap.get(aggregator);
        if (leverageList.isEmpty()) { //из этого ДИ уже забрали все плечи с пустым атрибутом контракт
          continue;
        }
        // Заберем в этот ДИ плечи с пустым атрибутом контракт
        if (subAggregator.getContract_id() != null) {
          subAggs.stream()
            .filter(agg -> agg.getContract_id() == null)
            .forEach(agg -> {
              List<StoringLog> lst = aggSubMap.get(agg);
              leverageList.addAll(lst);
              lst.clear();
            });
        }

        long cntContracts = leverageList.stream().map(l -> l.contract_id).filter(Objects::nonNull).distinct().count();
        StoringLog leverage0 = leverageList.get(0);

        StoringDocument doc = new StoringDocument();
        doc.shipper_id = subAggregator.getShipper_id();
        doc.shipperAddress_id = subAggregator.getShipperAddress_id();
        doc.contractor_id = subAggregator.getContractor_id();
        doc.contract_id = cntContracts == 1 ? leverage0.contract_id : subAggregator.getContract_id();
        doc.contractorContact_id = leverage0.contractorContact_id;
        doc.foreman_id = leverage0.foreman_id;
        doc.status_id = docInitStatusId;
        if (workflowId != null) {
          doc.workflowStep_workflow_id = workflowId;
          doc.workflowStep_id = wfService.getFirstStep(workflowId);
        }
        StormResult res = doc.save(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }

        StoringDocumentEntity document = entityManager.find(StoringDocumentEntity.class, doc.id);

        for (StoringLog leverage : leverageList) {
          assert leverage.jobComponentLogistic_id != null;
          JobComponentLogisticEntity jcl = entityManager.find(JobComponentLogisticEntity.class, leverage.jobComponentLogistic_id);
          if (jcl != null) {
            jcl.setDocument(document);
            if (jcl.getContract() == null && subAggregator.contract_id != null) {
              ContractEntity contract = entityManager.find(ContractEntity.class, subAggregator.contract_id);
              jcl.setContract(contract);
            }
          }
          List<JobStepEntity> listJobStepEntity = jcl.getJobcomponent().getJobSteps();
          if (lvStatus != null && listJobStepEntity != null && !listJobStepEntity.isEmpty()) {
            JobStepEntity js = listJobStepEntity.get(0);
            js.setStatus(lvStatus);
          }
          logisticsOrderService.changeWorkflowStepByLeveragesStatus(leverage.logisticsorder_id); // Изменить шаг РП заявки
        }
        // Заполнение тарных мест из заявок
        List<Long> loIds = leverageList.stream()
          .map(l -> l.logisticsorder_id).filter(Objects::nonNull)
          .distinct().collect(Collectors.toList());
        List<LogisticsOrderPackages> pckList = StormEntity.asList(LogisticsOrderPackages.class, null, "",
          new Search().in("!logisticsorder_id", loIds));
        for (LogisticsOrderPackages loPck : pckList) {
          LeverageDocumentPackage docPck = copyEntity(loPck, new LeverageDocumentPackage(), mef -> true);
          docPck.document_id = doc.id;
          docPck.logisticsorderPackage_id = loPck.id;
          docPck.number = null;
          res = docPck.save(usr, false, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void consolidateStoringDocuments(Long documentId, List<Long> documentIds, UserBase usr) {
    if (ScmoTools.isEmptyId(documentId) || documentIds == null) {
      return;
    }
    StoringDocumentEntity baseDoc = entityManager.find(StoringDocumentEntity.class, documentId);
    if (baseDoc == null || baseDoc.getStatus() == null ||
      (!baseDoc.getStatus().getIsApproved() && !baseDoc.getStatus().getIsProcessing())) {
      throw new ApplicationException(String.format("Статус %s выбранного документа %s не соответствует правилам консолидации.",
        baseDoc != null && baseDoc.getStatus() != null ? baseDoc.getStatus().getStormSingleString() : STR_EMPTY,
        baseDoc != null ? baseDoc.getCode() : STR_EMPTY));
    }
    Map<Long, StoringDocumentEntity> docMap = entityManager
      .createQuery("select e from StoringDocumentEntity e where e.id in (:ids)", StoringDocumentEntity.class)
      .setParameter("ids", documentIds)
      .getResultStream().collect(Collectors.toMap(StoringDocumentEntity::getId, Function.identity()));
    List<Long> docIds = documentIds.stream()
      .filter(id -> !documentId.equals(id))
      .filter(id -> {
        StoringDocumentEntity doc = docMap.get(id);
        return doc != null && doc.getStatus() != null &&
          (doc.getStatus().getIsApproved() || doc.getStatus().getIsProcessing());
      })
      .collect(Collectors.toList());
    if (docIds.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не проведена, нет ни одного документа исполнения, подпадающего под правила консолидации.");
      return;
    }
    List<JobLeverage> leverages = StormEntity.asStream(JobLeverage.class, usr, "",
        new Search().in("document_id", docIds))
      .filter(l -> Objects.equals(l.shipper_id, baseDoc.getShipper() != null ? baseDoc.getShipper().getId() : null))
      .filter(l -> Objects.equals(l.shipperAddress_id, baseDoc.getShipperAddress() != null ? baseDoc.getShipperAddress().getId() : null))
      .filter(l -> Objects.equals(l.contractor_id, baseDoc.getContractor() != null ? baseDoc.getContractor().getId() : null))
      .filter(l -> {
          if (l.contract_id == null || baseDoc.getContract() == null || l.contract_id.equals(baseDoc.getContract().getId())) {
            return true;
          }
          ContractEntity contract = entityManager.find(ContractEntity.class, l.contract_id);
          return Objects.equals(contract.getView().getRootContract(), baseDoc.getContract().getView().getRootContract());
        }
      )
      .collect(Collectors.toList());
    if (leverages.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не проведена, нет ни одного документа исполнения, подпадающего под правила консолидации.");
      return;
    }
    // Группируем плечи кандидаты на перенос по головному контракту
    Map<Long, List<JobLeverage>> leverageMap = leverages.stream()
      .collect(Collectors.groupingBy(l -> {
        if (l.contract_id == null) {
          return EMPTY_ID;
        }
        ContractEntity contract = entityManager.find(ContractEntity.class, l.contract_id);
        return contract.getView().getRootContract() != null ? contract.getView().getRootContract().getId() : l.contract_id; //getRootContract() не д.б. NULL
      }));

    StormResult res;
    Long contractorId = baseDoc.getContractor() != null ? baseDoc.getContractor().getId() : null;
    Long contractId = baseDoc.getContract() != null ? baseDoc.getContract().getId() : null;
    if (contractId == null) {
      // Возьмем головной контракт по которому больше плеч
      Optional<Map.Entry<Long, List<JobLeverage>>> contractToDoc = leverageMap.entrySet().stream()
        .filter(entry -> !EMPTY_ID.equals(entry.getKey()))
        .max(Comparator.comparingInt(entry -> entry.getValue().size()));
      if (contractToDoc.isPresent()) {
        contractId = contractToDoc.get().getKey();
        if (contractorId == null) {
          ContractEntity contract = entityManager.find(ContractEntity.class, contractId);
          contractorId = contract.getContractor() != null ? contract.getContractor().getId() : null;
        }
      }
    } else {
      ContractEntity contract = entityManager.find(ContractEntity.class, contractId);
      contractId = contract.getView().getRootContract() != null ? contract.getView().getRootContract().getId() : contractId; //getRootContract() не д.б. NULL
      if (contractorId == null) {
        contractorId = contract.getContractor() != null ? contract.getContractor().getId() : null;
      }
    }

    // При необходимости обновим базовый документ
    if (leverageMap.containsKey(contractId)) {
      List<Long> contracts = leverageMap.get(contractId).stream()
        .map(l -> l.contract_id)
        .distinct().collect(Collectors.toList());
      if (contracts.size() == 1) {
        Long lContractId = contracts.get(0);
        if (Objects.equals(lContractId, baseDoc.getContract().getId())) {
          contractId = lContractId; //если во всех консолидируемых плечах контракт совпадает с документом, то в документе контракт не меняем
        }
      }
    } else { //если в консолидируемых плечах контракт пустой, то в документе контракт не меняем
      contractId = baseDoc.getContract().getId();
    }
    if (!Objects.equals(contractId, baseDoc.getContract().getId())) {
      StoringDocument doc = findByID(StoringDocument.class, documentId);
      doc.contract_id = contractId;
      doc.contractor_id = contractorId;
      res = doc.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    // Плечи для переноса
    leverages = leverageMap.containsKey(contractId) ? leverageMap.get(contractId) : new ArrayList<>();
    if (leverageMap.containsKey(EMPTY_ID)) {
      leverages.addAll(leverageMap.get(EMPTY_ID));
    }
    // Перенос строк в базовый документ
    docIds = leverages.stream().map(l -> l.document_id).distinct().collect(Collectors.toList());
    List<Long> unprocessedDocIds = new ArrayList<>(documentIds);
    unprocessedDocIds.remove(documentId);
    unprocessedDocIds.removeAll(docIds);
    // Определим требуемый статус плеча по существующим плечам базового документа
    // TODO использовать более надежный способ определения статуса плеч через шаг документа,
    //  либо менять статусы плеч через откат-накат шагов документа
    List<JobStepEntity> jsOldList = entityManager
      .createQuery("select e.firstJobstep from TransportationLogViewEntity e " +
        "where e.document.id = :id and e.firstJobstep is not null", JobStepEntity.class)
      .setParameter("id", documentId)
      .getResultList();
    StatusEntity toStatus = jsOldList.stream().map(JobStepEntity::getStatus).filter(Objects::nonNull).findAny().orElse(null);
    LocalDateTime datePromisedEnd = jsOldList.stream().map(JobStepEntity::getDatePromisedEnd).filter(Objects::nonNull).findAny().orElse(null);
    for (JobLeverage leverage : leverages) {
      leverage.document_id = documentId;
      leverage.contract_id = ScmoTools.coalesce(leverage.contract_id, contractId);
      leverage.contractor_id = ScmoTools.coalesce(leverage.contractor_id, contractorId);
      res = leverage.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
    // Привести статус плеч в соответствие с шагом документа
    List<Long> jcIds = leverages.stream().map(StormEntity::getId).collect(Collectors.toList());
    List<JobStepEntity> jsNewList = entityManager
      .createQuery("select e from JobStepEntity e where e.jobcomponent.id in (:ids)", JobStepEntity.class)
      .setParameter("ids", jcIds)
      .getResultList();
    for (JobStepEntity js : jsNewList) {
      if (toStatus != null) {
        js.setStatus(toStatus);
      }
      if (!Objects.equals(js.getDatePromisedEnd(), datePromisedEnd)) {
        js.setDatePromisedEnd(datePromisedEnd);
      }
    }
    // Вдруг не все строки из документов были перенесены
    List<LeverageDocumentEntity> wrongDocs = entityManager
      .createQuery("select distinct e.document from JobComponentLogisticEntity e where e.document.id in (:ids)", LeverageDocumentEntity.class)
      .setParameter("ids", docIds)
      .getResultList();
    if (!wrongDocs.isEmpty()) {
      throw new ApplicationException(String.format("Не все строки из документов %s подпадают под правила консолидации.",
        wrongDocs.stream()
          .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
          .sorted().collect(Collectors.joining(STR_COMMA_SPACE)))
      );
    }
    // Перенос услуг
    Map<Service2ContractEntity, LeverageDocumentServiceEntity> existingServices = entityManager
      .createQuery("select e from LeverageDocumentServiceEntity e where e.document.id = :id", LeverageDocumentServiceEntity.class)
      .setParameter("id", documentId)
      .getResultStream().collect(Collectors.toMap(LeverageDocumentServiceEntity::getService2Contract, Function.identity(), (f, s) -> f));
    List<LeverageDocumentServiceEntity> services = entityManager
      .createQuery("select e from LeverageDocumentServiceEntity e where e.document.id in (:ids)", LeverageDocumentServiceEntity.class)
      .setParameter("ids", docIds)
      .getResultList();
    for (LeverageDocumentServiceEntity service : services) {
      if (existingServices.containsKey(service.getService2Contract())) {
        entityManager.remove(service);
      } else {
        service.setDocument(baseDoc);
        if (service.getService2Contract().getUnitmeasure() != null && "166".equals(service.getService2Contract().getUnitmeasure().getCode())) {
          service.setQty(LeverageDocumentService.calcQty(documentId, entityManager));
        }
        existingServices.put(service.getService2Contract(), service);
      }
    }
    // Удаление документов c переносом тары
    int lastNumber = 1;
    if (!baseDoc.getLeverageDocumentPackages().isEmpty()) {
      lastNumber = baseDoc.getLeverageDocumentPackages().get(baseDoc.getLeverageDocumentPackages().size() - 1).getNumber() + 1;
    }
    // Удаление документов
    for (Long docId : docIds) {
      // перенос тары
      LeverageDocumentEntity cDoc = entityManager.find(LeverageDocumentEntity.class, docId);
      for (LeverageDocumentPackageEntity lpd : cDoc.getLeverageDocumentPackages()) {
        lpd.setDocument(baseDoc);
        lpd.setNumber(lastNumber);
        lastNumber = lastNumber + 1;
      }
      StormCache.remove(StoringDocument.class, docId);
      StoringDocument doc = StormEntity.findByID(StoringDocument.class, docId);
      res = doc.delete(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    if (unprocessedDocIds.isEmpty()) {
      usr.createMessage(UserMessageLevel.INFO, "Консолидация прошла успешно");
      return;
    }
    String docCodes = docIds.stream()
      .map(docMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    String msg = String.format("Документы %s были консолидированы.", docCodes);
    usr.createMessage(UserMessageLevel.INFO, msg);
    docCodes = unprocessedDocIds.stream()
      .map(docMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    msg = String.format("Документы %s не подпадают под правила консолидации.", docCodes);
    usr.createMessage(UserMessageLevel.WARN, msg);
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
    Long jsNewStatusId = stService.getInitStatusId(StatusAllowedJobStepLog.class, usr);
    JobComponentEntity parentJc = getParentLeverage(leverage);
    JobStepEntity jobStep;
    if (parentJc.getJobSteps() == null || parentJc.getJobSteps().isEmpty()) {
      if (parentJc.getBomLevel() == 1) {
        // При формировании ПСИ не из ТСИ, у компонента 1-го уровня может не оказаться захода. Значит надо создать его.
        LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, parentJc.getPrimarydemand().getId());
        if (lo == null) {
          throw new ApplicationException("Не найдена логистическая заявка!");
        }
        if (parentJc.getDateDue() == null) { //такое возможно если создаем ПСИ в непланируемом статусе
          parentJc.setDateDue(lo.getDateDue() != null ? lo.getDateDue() :  LocalDateTime.now().withNano(0));
        }
        jobStep = new JobStepEntity();
        jobStep.setJobcomponent(parentJc);
        jobStep.setQtyProduction(parentJc.getQtyProduction());
        jobStep.setNumber(10);
        jobStep.setStatus(entityManager.getReference(StatusEntity.class, jsNewStatusId));
        jobStep.setMlmNode(lo.getMlmNode() != null ? lo.getMlmNode() : getLogisticSite());
        jobStep.setStepPlaningParms(MlmNode.STEPPLANNINGPARMS.BYSTEP.name());
        jobStep.setControlIssue(Site.CONTROL_ISSUE.NOT);
        jobStep.setProductionTime(BigDecimal.ZERO);
        jobStep.setIsProductionTimeFixed(false);
        jobStep.setDateArrival(parentJc.getDateDue());
        jobStep.setDatePromisedEnd(leverage.date_promised_end);
        String jsSS = parentJc.getItem().getName() + ": " + jobStep.getNumber();
        jobStep.setStormSingleString(jsSS);
        entityManager.persist(jobStep);
      } else {
        throw new ApplicationException("У следующего плеча отсутствует заход.");
      }
    } else {
      jobStep = parentJc.getJobSteps().get(0);
    }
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

    JobComponentLogisticEntity jcExt = new JobComponentLogisticEntity();
    jcExt.setJobcomponent(jc);
    fillJobComponentLogistic(leverage, jcExt);
    entityManager.persist(jcExt);

    // Заход компонента
    JobStepEntity js = new JobStepEntity();
    js.setJobcomponent(jc);
    js.setQtyProduction(jc.getQtyProduction());
    js.setNumber(10);
    js.setStatus(entityManager.getReference(StatusEntity.class, jsNewStatusId));
    js.setMlmNode(mlmNode);
//TODO    js.setSteptype(JPAHelper.getReference(StepTypeEntity.class, step.steptype_id, entityManager));
    js.setStepPlaningParms(MlmNode.STEPPLANNINGPARMS.BYSTEP.name());
    js.setControlIssue(Site.CONTROL_ISSUE.NOT);
    js.setProductionTime(leverage.production_time != null ? leverage.production_time : BigDecimal.ZERO);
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
      .createQuery("select jc from JobComponentLogisticEntity e " +
        "join e.jobcomponent jc " +
        "where jc.jobstep.id = :jsId and jc.id != :exclJcId " +
        "  and e.extensionType = :extType", JobComponentEntity.class)
      .setParameter("jsId", oldJobStepId)
      .setParameter("exclJcId", exclJobCompId)
      .setParameter("extType", JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE)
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
  private void setRouteRevisionExternalCols(JobLeverage leverage, RouteRevisionLog routeRevision) {
    List<MetaEntityField> rrevCols = MetaEntityField.getEntityBaseColumns(RouteRevisionLog.class).stream()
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
  private void setItemExternalCols(JobLeverage leverage, ItemLog item) {
    List<MetaEntityField> itemCols = MetaEntityField.getEntityBaseColumns(ItemLog.class).stream()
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
   * <b>Обозначения атрибутов классификатора должны в точности соответствовать RU обозначению атрибутов в RouteRevisionLog !!!</b>
   */
  private void setClassifierAttrValues(RouteRevisionLog routeRevision, Long logisticClassificationId, Long entityId) {
    if (logisticClassificationId != null && entityId != null &&
      routeRevision.externalCols != null && !routeRevision.externalCols.isEmpty()) {
      Map<String, String> rrevCols = MetaEntityField.getEntityBaseColumns(RouteRevisionLog.class).stream()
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

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public void findAndAddMetaEntityRef(Long leverageId, String leverageType, List<MetaEntityRef> refs, String fromClassName) {
    refs.clear();
    if (leverageId == null) {
      return;
    }
    // Если по какой-то причине тип плеча не подтянулся
    if (leverageType == null) {
      TransportationLogViewEntity leverage = entityManager.find(TransportationLogViewEntity.class, leverageId);
      if (leverage == null || leverage.getItemLogistic() == null ||
        leverage.getItemLogistic().getServiceType() == null || leverage.getItemLogistic().getServiceType().getLeverageType() == null ) {
        return;
      }
      leverageType = leverage.getItemLogistic().getServiceType().getLeverageType().name();
    }
    ServiceType.LEVERAGE_TYPE type = ServiceType.LEVERAGE_TYPE.valueOf(leverageType);
    MetaEntityRef ref = self.getPublicator(type, leverageId);
    if (ref != null) {
      refs.add(ref);
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED, readOnly = true)
  public MetaEntityRef getPublicator(ServiceType.LEVERAGE_TYPE leverageType, Long leverageId) {
    if (leverageId == null) {
      return null;
    }

    Class<? extends StormEntity> pubClass = null;

    if (leverageType.equals(ServiceType.LEVERAGE_TYPE.TRANSPORT)) {
      pubClass = TransportationLog.class;
    } else if (leverageType.equals(ServiceType.LEVERAGE_TYPE.MULTIPURPOSE)) {
      pubClass = MultipurposeHaulLog.class;
    } else if (leverageType.equals(ServiceType.LEVERAGE_TYPE.STORING)) {
      pubClass = StoringLog.class;
    } //TODO прочие типы плечей надо тоже добавить? когда будут для них экраны

    if (pubClass != null) {
      MetaEntity me = MetaEntity.getForEntityClass(pubClass);
      MetaEntityRef ref = new MetaEntityRef();
      ref.name = me.descr;
      ref.targetEntity_id = me.getId();
      ref.url = Storm.getDetailURL(me, leverageId);
      ref.order_num = 10;
      ref.useAsAction = false;
      ref.in_new_tab = true;
      ref.typeDevice = TypeDevice.PC.name();

      return ref;
    }

    return null;
  }

}
