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
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.scmo.base.StormEntityHelper;
import ru.rightstep.core.utils.HttpRequestHelper;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.models.scmo_jm.*;
import ru.rightstep.logistic.models.scmo_jm.service.JobLeverageService;
import ru.rightstep.logistic.models.scmo_lgstcs.*;
import ru.rightstep.logistic.models.scmo_lgstcs.service.LogisticsOrderService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_mdm.ItemLog;
import ru.rightstep.logistic.models.scmo_mdm.ItemLogistic;
import ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLog;
import ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic;
import ru.rightstep.logistic.models.scmo_pdm.service.IRouteRevisionServiceLogistic;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.bpm.WorkflowStepEntity;
import ru.rightstep.scmo.domain.entity.dm.PrimaryDemandEntity;
import ru.rightstep.scmo.domain.entity.hrm.EmployeeEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentEntity;
import ru.rightstep.scmo.domain.entity.jm.JobStepEntity;
import ru.rightstep.scmo.domain.entity.mdm.*;
import ru.rightstep.scmo.domain.entity.mlm.MlmNodeEntity;
import ru.rightstep.scmo.domain.entity.mlm.SiteEntity;
import ru.rightstep.scmo.domain.entity.mlm.StockNodeEntity;
import ru.rightstep.scmo.domain.entity.pdm.RouteEntity;
import ru.rightstep.scmo.domain.entity.sys.ObjectMessageType;
import ru.rightstep.scmo.events.TransactionAfterCommitEvent;
import ru.rightstep.scmo.models.scmo_adm.*;
import ru.rightstep.scmo.models.scmo_bpm.service.IWorkflowService;
import ru.rightstep.scmo.models.scmo_dm.service.PrimaryDemandService;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_hrm.service.IEmployeeService;
import ru.rightstep.scmo.models.scmo_jm.JobComponent;
import ru.rightstep.scmo.models.scmo_mdm.Status;
import ru.rightstep.scmo.models.scmo_mdm.StatusAllowed;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusTransitionService;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.models.scmo_mlm.Site;
import ru.rightstep.scmo.models.scmo_pdm.Component;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.scmo.models.scmo_pdm.service.IRouteRevisionService;
import ru.rightstep.scmo.models.scmo_sys.ObjectMessage;
import ru.rightstep.scmo.models.scmo_sys.service.IObjectMessageService;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.utils.ScmoTools;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.lang.Boolean.TRUE;
import static java.math.BigDecimal.ZERO;
import static ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity.EXTENSION_TYPE.LEVERAGE;
import static ru.rightstep.logistic.models.scmo_jm.TransportationLog.*;
import static ru.rightstep.logistic.models.scmo_lgstcs.ServiceType.LEVERAGE_TYPE.*;
import static ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults.ERR_EMPTY_DEFAULTS;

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

//  @Autowired
//  private IClassifierService classifierService;

  @Autowired
  protected StatusTransitionService stService;

  @Autowired
  protected IWorkflowService wfService;

  @Autowired
  protected LogisticsOrderService logisticsOrderService;

  @Autowired
  protected ServiceLeverageDocument serviceLeverageDocument;

  @Autowired
  protected PrimaryDemandService primaryDemandService;

  @Autowired
  protected IEmployeeService employeeService;

  @Autowired
  protected IObjectMessageService objectMessageService;


  private static class TrDocAggregator {
    private Long shipper_id;
    private Long shipperAddress_id;
    private Long receiver_id;
    private Long receiverAddress_id;
    private Long transportationType_id;
    private Long shippingStockNode_id;
    private Long storingStockNode_id;

    public TrDocAggregator(TransportationLog leverage) {
      this.shipper_id = leverage.shipper_id;
      this.shipperAddress_id = leverage.shipperAddress_id;
      this.receiver_id = leverage.receiver_id;
      this.receiverAddress_id = leverage.receiverAddress_id;
      this.transportationType_id = leverage.transportationType_id;
      this.shippingStockNode_id = leverage.shippingStockNode_id;
      this.storingStockNode_id = leverage.storingStockNode_id;
    }

    @Override
    public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("sh:").append(this.shipper_id).append(";")
        .append("sa:").append(this.shipperAddress_id).append(";")
        .append("rv:").append(this.receiver_id).append(";")
        .append("ra:").append(this.receiverAddress_id).append(";")
        .append("tt:").append(this.transportationType_id).append(";")
        .append("shsn:").append(this.shippingStockNode_id).append(";")
        .append("stsn:").append(this.storingStockNode_id).append(";")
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
    public Long getShippingStockNode_id() {
      return shippingStockNode_id;
    }
    public Long getStoringStockNode_id() {
      return storingStockNode_id;
    }
  }

//  private class TrDocSubAggregator extends TrDocAggregator {
//    private Long contractor_id;
//    private Long contract_id;
//
//    public TrDocSubAggregator(TransportationLog leverage) {
//      super(leverage);
//      this.contractor_id = leverage.contractor_id;
//      this.contract_id = leverage.contract_id;
//      if (this.contract_id != null) {
//        ContractEntity contract = entityManager.find(ContractEntity.class, this.contract_id);
//        if (contract != null && contract.getView().getRootContract() != null) {
//          this.contract_id = contract.getView().getRootContract().getId();
//        }
//        if (contract != null && this.contractor_id == null && contract.getContractor() != null) {
//          this.contractor_id = contract.getContractor().getId();
//        }
//      }
//    }
//
//    @Override
//    public String toString() {
//      StringBuilder sb = new StringBuilder();
//      sb.append("sh:").append(this.getShipper_id()).append(";")
//        .append("sa:").append(this.getShipperAddress_id()).append(";")
//        .append("rv:").append(this.getReceiver_id()).append(";")
//        .append("ra:").append(this.getReceiverAddress_id()).append(";")
//        .append("tt:").append(this.getTransportationType_id()).append(";")
//        .append("cr:").append(this.contractor_id).append(";")
//        .append("ct:").append(this.contract_id).append(";")
//      ;
//      return sb.toString();
//    }
//
//    public Long getContractor_id() {
//      return contractor_id;
//    }
//    public Long getContract_id() {
//      return contract_id;
//    }
//  }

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
        .append("cr:").append(this.getContractor_id()).append(";")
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
    private Long stockNode_id;

    public StDocAggregator(StoringLog leverage) {
      this.shipper_id = leverage.shipper_id;
      this.shipperAddress_id = leverage.shipperAddress_id;
      this.contractor_id = leverage.contractor_id;
      this.stockNode_id = leverage.stockNode_id;
    }

    public StDocAggregator(TransportationLogViewEntity leverage) {
      if (leverage.getItemLogistic() != null) {
        this.shipper_id = getEntityId(leverage.getItemLogistic().getShipper());
        this.shipperAddress_id = getEntityId(leverage.getItemLogistic().getShipperAddress());
      }
      if (leverage.getJobComponentLogistic() != null) {
        this.contractor_id = getEntityId(leverage.getJobComponentLogistic().getContractor());
        this.stockNode_id = getEntityId(leverage.getJobComponentLogistic().getStockNode());
      }
    }

    public StDocAggregator(LeverageDocumentEntity document) {
      this.shipper_id = getEntityId(document.getShipper());
      this.shipperAddress_id = getEntityId(document.getShipperAddress());
      this.contractor_id = getEntityId(document.getContractor());
      this.stockNode_id = getEntityId(document.getStockNode());
    }

    @Override
    public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("sh:").append(this.getShipper_id()).append(";")
        .append("sa:").append(this.getShipperAddress_id()).append(";")
        .append("sn:").append(this.getStockNode_id()).append(";")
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
    public Long getStockNode_id() {
      return stockNode_id;
    }
  }

  private class StDocSubAggregator extends StDocAggregator {
    private Long contract_id;

    public StDocSubAggregator(StoringLog leverage) {
      super(leverage);
      this.contract_id = leverage.contract_id;
//      if (this.contract_id != null) {
//        ContractEntity contract = entityManager.find(ContractEntity.class, this.contract_id);
//        if (contract != null && contract.getView().getRootContract() != null) {
//          this.contract_id = contract.getView().getRootContract().getId();
//        }
//      }
    }

    public StDocSubAggregator(TransportationLogViewEntity leverage) {
      super(leverage);
      if (leverage.getJobComponentLogistic() != null) {
        ContractEntity contract = leverage.getJobComponentLogistic().getContract();
//        if (contract != null && contract.getView().getRootContract() != null) {
//          this.contract_id = contract.getView().getRootContract().getId();
//        }
        if (contract != null) {
          this.contract_id = contract.getId();
        }
      }
    }

    public StDocSubAggregator(LeverageDocumentEntity document) {
      super(document);
      this.contract_id = getEntityId(document.getContract());
    }

    @Override
    public String toString() {
      StringBuilder sb = new StringBuilder(super.toString());
      sb.append("ct:").append(this.getContract_id()).append(";")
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
      setItemExternalCols(leverage, item); // Заполним значения атрибутов ItemLogistic из соответствующих атрибутов JobLeverage
      item.name = routeRevisionServiceLogistic.calcLeverageName(item);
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
        siteEn = routeRevisionServiceLogistic.getLogisticSite();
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
      setRouteRevisionExternalCols(leverage, routeRevision); // Заполним значения атрибутов RouteRevisionLogistic из соответствующих атрибутов JobLeverage
      res = routeRevision.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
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

    if (needObsoleteLeverage(leverage.id)) {
      // Перенос плеча в аннулированную дочернюю логистическую заявку
      LogisticsOrderEntity loArchive = findOrCreateArchiveLogisticsOrder(leverage.primarydemand_id, usr);
      Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE); //statusService.getObsoleteStatusId();
      StatusEntity status = JPAHelper.getReference(StatusEntity.class, statusObsoleteId, entityManager);
      JobComponentEntity parentJcArchive = entityManager
        .createQuery("select e from JobComponentEntity e " +
          "where e.primarydemand.id = :primarydemandId " +
          "  and e.bomLevel = 1", JobComponentEntity.class)
        .setParameter("primarydemandId", loArchive.getId())
        .getResultStream().findAny().orElse(null);
      assert parentJcArchive != null;
      JobStepEntity jsArchive = entityManager
        .createQuery("select e from JobStepEntity e where e.jobcomponent.id = :jcId", JobStepEntity.class)
        .setParameter("jcId", parentJcArchive.getId())
        .getResultStream().findAny().orElse(null);
      jc.setPrimarydemand(loArchive);
      jc.setRootJobComponent(parentJcArchive);
      jc.setParentJobComponent(parentJcArchive);
      jc.setJobstep(jsArchive);
      jc.setBomLevel(2);
      if (jc.getJobSteps() != null) {
        jc.getJobSteps().forEach(js -> js.setStatus(status));
      }
    } else {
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
    // В логистической заявке при удалении всех плеч убрать значение атрибута Маршрут
    boolean leverageExists = entityManager
      .createQuery("select e.id from JobComponentEntity e " +
        "where e.bomLevel > 1 and e.primarydemand.id = :pdId", Long.class)
      .setParameter("pdId", pdId)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    if (!leverageExists && pd != null && pd.getRouterevision() != null) {
      pd.setRoute(null);
      pd.setRouterevision(null);
    }
  }

  /**
   * Проверка необходимости аннулирования плеча логистической заявки вместо удаления
   *
   * @param leverageId ID плеча заявки (JobComponent)
   * @return TRUE - плечо требуется аннулировать, FALSE - плечо можно удалить
   */
  private boolean needObsoleteLeverage(Long leverageId) {
    // Есть сообщения
    boolean toObsolete = entityManager
      .createQuery("select e.id from ObjectMessageEntity e where e.objectId = :objectId", Long.class)
      .setParameter("objectId", leverageId)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    // Есть вложения
    toObsolete = toObsolete || entityManager
      .createQuery("select e.id from FileToEntityBaseEntity e where e.entityId = :entityId", Long.class)
      .setParameter("entityId", leverageId)
      .setMaxResults(1).getResultStream().findAny().isPresent();
    return toObsolete;
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public LogisticsOrderEntity findOrCreateArchiveLogisticsOrder(Long logisticsorderId, UserBase usr) {
    LogisticsOrderEntity obsoleteLogisticsOrder = entityManager
      .createQuery("select e from LogisticsOrderEntity  e " +
        "where e.parentPrimaryDemand.id = :parentPDId " +
        "  and e.isArchive = true", LogisticsOrderEntity.class)
      .setParameter("parentPDId", logisticsorderId)
      .setMaxResults(1).getResultStream().findAny().orElse(null);
    if (obsoleteLogisticsOrder == null) {
      LogisticsOrderEntity parentLogisticsOrder = entityManager.find(LogisticsOrderEntity.class, logisticsorderId);
      assert parentLogisticsOrder != null;
      Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE); //statusService.getObsoleteStatusId();
      Long stepId = logisticsOrderService.getWorkflowStepId(logisticsorderId, statusObsoleteId);
      if (stepId == null) {
        StatusEntity status = entityManager.find(StatusEntity.class, statusObsoleteId);
        String msg = String.format("Не удалось определить шаг логистической заявки с изменением статуса на \"%s\".", status.getName());
        throw new ApplicationException(msg);
      }
      // Создать новую пустую дочернюю заявку с компонентом верхнего уровня
      LogisticsOrder logisticsOrder = new LogisticsOrder();
      logisticsOrder.parent_primarydemand_id = logisticsorderId;
      logisticsOrder.str_code = parentLogisticsOrder.getCode() + "А";
      logisticsOrder.workflowStep_id = stepId;
      logisticsOrder.status_id = statusObsoleteId;
      logisticsOrder.date_due = parentLogisticsOrder.getDateDue();
      logisticsOrder.isArchive = true;
      StormResult res = logisticsOrder.save(usr, true, true, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
      obsoleteLogisticsOrder = entityManager.find(LogisticsOrderEntity.class, logisticsOrder.id);
      primaryDemandService.setQty(obsoleteLogisticsOrder, logisticsOrder.getQty(), false, false); //здесь создается компонент 1-го уровня
      JobComponentEntity jc = entityManager
        .createQuery("select e from JobComponentEntity e " +
          "where e.primarydemand.id = :primarydemandId " +
          "  and e.bomLevel = 1", JobComponentEntity.class)
        .setParameter("primarydemandId", logisticsOrder.id)
        .getResultStream().findAny().orElse(null);
      assert jc != null;
      if (jc.getDateDue() == null) { //такое возможно если создаем ПСИ в непланируемом статусе
        jc.setDateDue(LocalDateTime.now().withNano(0));
      }
      if (jc.getJobSteps() == null || jc.getJobSteps().isEmpty()) {
        JobStepEntity jobStep = new JobStepEntity();
        jobStep.setJobcomponent(jc);
        jobStep.setQtyProduction(jc.getQtyProduction());
        jobStep.setNumber(10);
        jobStep.setStatus(entityManager.getReference(StatusEntity.class, stService.getInitStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr)));
        jobStep.setMlmNode(routeRevisionServiceLogistic.getLogisticSite());
        jobStep.setStepPlaningParms(MlmNode.STEPPLANNINGPARMS.BYSTEP.name());
        jobStep.setControlIssue(Site.CONTROL_ISSUE.NOT);
        jobStep.setProductionTime(BigDecimal.ZERO);
//        jobStep.setIsProductionTimeFixed(false);
        jobStep.setFixedProductionTime(BigDecimal.ZERO);
        jobStep.setDateArrival(LocalDateTime.now());
        jobStep.setDatePromisedEnd(LocalDateTime.now());
        jobStep.setDateActualStart(LocalDateTime.now());
        jobStep.setDateActualEnd(LocalDateTime.now());
        String jsSS = jc.getItem().getName() + ": " + jobStep.getNumber();
        jobStep.setStormSingleString(jsSS);
        entityManager.persist(jobStep);
      }
//      // Перевести заявку на шаг со статусом Аннулирован
//      Locale locale = HttpRequestHelper.getCurrentLocale();
//      Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE); //statusService.getObsoleteStatusId();
//      Long stepId = logisticsOrderService.getWorkflowStepId(logisticsorderId, statusObsoleteId);
//      if (stepId == null) {
//        StatusEntity status = entityManager.find(StatusEntity.class, statusObsoleteId);
//        String msg = String.format("Не удалось определить шаг логистической заявки с изменением статуса на \"%s\".", status.getName());
//        throw new ApplicationException(msg);
//      }
//      appContext.publishEvent(new TransactionAfterCommitEvent(() ->
//        wfService.changeStep(LogisticsOrderEntity.class, logisticsorderId, stepId, null, null, false, locale)
//      ));
    }
    return obsoleteLogisticsOrder;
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
    JobComponent jobComponent = findByID(JobComponent.class, jobComponentId);
    if (jobComponent == null) {
      return self.createLeverage(leverage, usr); // Если вдруг пришло плечо которого нет, надо его создать
    }
    Long jsId = jobComponent.findFirstJobStep() != null ? jobComponent.findFirstJobStep().id : null;

    JobLeverage dbLeverage = findByIDInNewTransRO(JobLeverage.class, jobComponentId);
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
          jobComponent = findByID(JobComponent.class, jobComponentId);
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
      if (!Objects.equals(leverage.js_date_promised_end, dbLeverage.js_date_promised_end)) {
        js.setDatePromisedEnd(leverage.js_date_promised_end);
      }
      if (!Objects.equals(leverage.js_date_actual_start, dbLeverage.js_date_actual_start)) {
        js.setDateActualStart(leverage.js_date_actual_start);
      }
      if (!Objects.equals(leverage.js_date_actual_end, dbLeverage.js_date_actual_end)) {
        js.setDateActualEnd(leverage.js_date_actual_end);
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

    ItemLog item = findByID(ItemLog.class, leverage.item_id);
    setItemExternalCols(leverage, item); // Заполним значения атрибутов ItemLogistic из соответствующих атрибутов JobLeverage
    res = item.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }

    if (leverage.updateDocument && TRANSPORT.name().equals(leverage.leverageType) &&
      leverage.document_id != null) {
      serviceLeverageDocument.updateShipperAndReceiverByLines(leverage.document_id, usr);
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
    jcExt.setStockNode(leverage.stockNode_id != null ? entityManager.getReference(StockNodeEntity.class, leverage.stockNode_id) : null);
    jcExt.setReceiptDocuments(leverage.receiptDocuments);
    jcExt.setIssueDocuments(leverage.issueDocuments);
    jcExt.setDocumentReceipt(leverage.documentReceipt);
    jcExt.setDateDocumentReceipt(leverage.dateDocumentReceipt);
    jcExt.setDocumentIssue(leverage.documentIssue);
    jcExt.setDateDocumentIssue(leverage.dateDocumentIssue);
    jcExt.setDescription(leverage.description);

    Set<ContractorContactEmailEntity> emails = new HashSet<>();
    if (StringUtils.isNotBlank(leverage.shipperEmails_ids)) {
      for (Long id : ScmoTools.StringToIds(leverage.shipperEmails_ids)) {
        ContractorContactEmailEntity email = entityManager.getReference(ContractorContactEmailEntity.class, id);
        if (email != null) {
          emails.add(email);
        }
      }
    }
    jcExt.setShipperEmails(emails);

    Set<ContractorContactPhoneEntity> phones = new HashSet<>();
    if (StringUtils.isNotBlank(leverage.shipperPhones_ids)) {
      for (Long id : ScmoTools.StringToIds(leverage.shipperPhones_ids)) {
        ContractorContactPhoneEntity phone = entityManager.getReference(ContractorContactPhoneEntity.class, id);
        if (phone != null) {
          phones.add(phone);
        }
      }
    }
    jcExt.setShipperPhones(phones);

    emails = new HashSet<>();
    if (StringUtils.isNotBlank(leverage.receiverEmails_ids)) {
      for (Long id : ScmoTools.StringToIds(leverage.receiverEmails_ids)) {
        ContractorContactEmailEntity email = entityManager.getReference(ContractorContactEmailEntity.class, id);
        if (email != null) {
          emails.add(email);
        }
      }
    }
    jcExt.setReceiverEmails(emails);

    phones = new HashSet<>();
    if (StringUtils.isNotBlank(leverage.receiverPhones_ids)) {
      for (Long id : ScmoTools.StringToIds(leverage.receiverPhones_ids)) {
        ContractorContactPhoneEntity phone = entityManager.getReference(ContractorContactPhoneEntity.class, id);
        if (phone != null) {
          phones.add(phone);
        }
      }
    }
    jcExt.setReceiverPhones(phones);

    emails = new HashSet<>();
    if (StringUtils.isNotBlank(leverage.contractorEmails_ids)) {
      for (Long id : ScmoTools.StringToIds(leverage.contractorEmails_ids)) {
        ContractorContactEmailEntity email = entityManager.getReference(ContractorContactEmailEntity.class, id);
        if (email != null) {
          emails.add(email);
        }
      }
    }
    jcExt.setContractorEmails(emails);

    phones = new HashSet<>();
    if (StringUtils.isNotBlank(leverage.contractorPhones_ids)) {
      for (Long id : ScmoTools.StringToIds(leverage.contractorPhones_ids)) {
        ContractorContactPhoneEntity phone = entityManager.getReference(ContractorContactPhoneEntity.class, id);
        if (phone != null) {
          phones.add(phone);
        }
      }
    }
    jcExt.setContractorPhones(phones);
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
          return status == null || (!status.getIsApproving() && !status.getIsStopped());
        } else {
          return true ;
        }
      })
      .findAny().ifPresent(l -> {
        throw new ApplicationException(LangRU.get(AbstractLeverageLog.ERR_LEVERAGE_STATUS));
      });
    Map<TrDocAggregator, List<TransportationLog>> mapDocAggregator = models.stream()
      .filter(l -> StringUtils.isBlank(l.document_ids))
      .filter(l -> l.logisticsorder_id != null)
      .filter(l -> {
        LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, l.logisticsorder_id);
        return lo != null && lo.getStatus() != null && (lo.getStatus().getIsApproving() || lo.getStatus().getIsProcessing());
      })
      .filter(l -> l.status_id != null)
      .filter(l -> {
        StatusEntity status = entityManager.find(StatusEntity.class, l.status_id);
        return status != null && (status.getIsApproving() || status.getIsStopped());
      })
      .collect(Collectors.groupingBy(TrDocAggregator::new));
    if (mapDocAggregator.isEmpty()) {
      return;
    }

//TODO вернуть после настройки матрицы статусов    Long docInitStatusId = stService.getInitStatusId(StatusAllowed.ENTITY_NAME_TRANSPORTATIONDOCUMENT, usr);
    Long docInitStatusId = StormCache.findIDByStr(Status.class, Status.APPROVED);
    if (docInitStatusId == null) {
      throw new ApplicationException("Для документов исполнения не настроена матрица допустимых переходов статусов.");
    }
    Long lvStatusId = stService.getApprovedStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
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

      long cntShipperContacts = leverageList.stream().map(l -> l.shipperContact_id).filter(Objects::nonNull).distinct().count();
      long cntShipperEmails = leverageList.stream().map(l -> new HashSet<>(ScmoTools.StringToIds(l.shipperEmails_ids))).distinct().count();
      long cntShipperPhones = leverageList.stream().map(l -> new HashSet<>(ScmoTools.StringToIds(l.shipperPhones_ids))).distinct().count();
      long cntReceiverContacts = leverageList.stream().map(l -> l.receiverContact_id).filter(Objects::nonNull).distinct().count();
      long cntReceiverEmails = leverageList.stream().map(l -> new HashSet<>(ScmoTools.StringToIds(l.receiverEmails_ids))).distinct().count();
      long cntReceiverPhones = leverageList.stream().map(l -> new HashSet<>(ScmoTools.StringToIds(l.receiverPhones_ids))).distinct().count();
      List<Long> contracts = leverageList.stream().map(l -> l.contract_id).filter(Objects::nonNull).distinct().collect(Collectors.toList());
      List<Long> contractors = leverageList.stream().map(l -> l.contractor_id).filter(Objects::nonNull).distinct().collect(Collectors.toList());
      List<Long> contractorContacts = leverageList.stream().map(l -> l.contractorContact_id).filter(Objects::nonNull).distinct().collect(Collectors.toList());
      TransportationLog leverage0 = leverageList.get(0);

      TransportationDocument doc = new TransportationDocument();
      doc.transportationType_id = docAggregator.getTransportationType_id();
      doc.shippingStockNode_id = docAggregator.getShippingStockNode_id();
      doc.storingStockNode_id = docAggregator.getStoringStockNode_id();
      doc.shipper_id = docAggregator.getShipper_id();
      doc.shipperAddress_id = docAggregator.getShipperAddress_id();
      doc.shipperContact_id = cntShipperContacts == 1 ? leverage0.shipperContact_id : null;
      doc.shipperEmails_ids = cntShipperEmails == 1 ? leverage0.shipperEmails_ids : null;
      doc.shipperPhones_ids = cntShipperPhones == 1 ? leverage0.shipperPhones_ids : null;
      doc.receiver_id = docAggregator.getReceiver_id();
      doc.receiverAddress_id = docAggregator.getReceiverAddress_id();
      doc.receiverContact_id = cntReceiverContacts == 1 ? leverage0.receiverContact_id : null;
      doc.receiverEmails_ids = cntReceiverEmails == 1 ? leverage0.receiverEmails_ids : null;
      doc.receiverPhones_ids = cntReceiverPhones == 1 ? leverage0.receiverPhones_ids : null;
      doc.contractor_id = contractors.size() == 1 ? contractors.get(0) : null;
      doc.contract_id = contracts.size() == 1 ? contracts.get(0) : null;
      doc.contractorContact_id = contractorContacts.size() == 1 ? contractorContacts.get(0) : null;
      doc.contractorNotification = false;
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

      TransportationDocumentEntity document = entityManager.getReference(TransportationDocumentEntity.class, doc.id);

      List<Long> leverageIds = leverageList.parallelStream().map(s -> s.id).collect(Collectors.toList());
      for (Long leverageId : leverageIds) {
        // Добавить строку документа
        TransportationLogViewEntity leverage = entityManager.find(TransportationLogViewEntity.class, leverageId);
        JobComponentLogisticEntity jcl = leverage.getJobComponentLogistic();
        if (jcl != null) {
          LeverageDocumentLineEntity line = new LeverageDocumentLineEntity();
          line.setDocument(document);
          line.setJobComponentLogistic(jcl);
          entityManager.persist(line);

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
          if (doc.foreman_id != null && jcl.getForeman() == null) {
            jcl.setForeman(entityManager.getReference(EmployeeEntity.class, doc.foreman_id));
          }
        }
        if (lvStatus != null &&
          jcl.getJobcomponent().getJobSteps() != null && !jcl.getJobcomponent().getJobSteps().isEmpty()) {
          JobStepEntity js = jcl.getJobcomponent().getJobSteps().get(0);
          js.setStatus(lvStatus);
        }
        logisticsOrderService.changeWorkflowStepByLeveragesStatus(leverage.getLogisticsorder().getId()); // Изменить шаг РП заявки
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
        docPck.totalServicesAmountBasicCurrency = null;
        docPck.totalServicesAmount = null;
        docPck.number = null;
        res = docPck.save(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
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
    Map<Long, TransportationDocumentEntity> allDocsMap = entityManager
      .createQuery("select e from TransportationDocumentEntity e where e.id in (:ids)", TransportationDocumentEntity.class)
      .setParameter("ids", documentIds)
      .getResultStream().collect(Collectors.toMap(TransportationDocumentEntity::getId, Function.identity()));
    List<TransportationDocumentEntity> docs = allDocsMap.values().stream()
      .filter(doc -> !documentId.equals(doc.getId()))
      .filter(doc -> doc.getStatus() != null && (doc.getStatus().getIsApproved() || doc.getStatus().getIsProcessing()))
      .filter(doc -> Objects.equals(doc.getShipper(), baseDoc.getShipper()))
      .filter(doc -> Objects.equals(doc.getShipperAddress(), baseDoc.getShipperAddress()))
      .filter(doc -> Objects.equals(doc.getReceiver(), baseDoc.getReceiver()))
      .filter(doc -> Objects.equals(doc.getReceiverAddress(), baseDoc.getReceiverAddress()))
      .filter(doc -> Objects.equals(doc.getTransportationType(), baseDoc.getTransportationType()))
      .filter(doc -> Objects.equals(doc.getShippingStockNode(), baseDoc.getShippingStockNode()))
      .filter(doc -> Objects.equals(doc.getStoringStockNode(), baseDoc.getStoringStockNode()))
      .collect(Collectors.toList());
    if (docs.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не проведена, нет ни одного документа исполнения, подпадающего под правила консолидации.");
      return;
    }
    // Постановка: Разрешить консолидацию нескольких ДИ транспортировки с одинаковым складом отгрузки с дочерними ДИ
    //   хранения отгрузки или без них (на шагах Ожидание этапа и Отгрузка (в статусе Утвержден) у ДИ Транспортировка
    //   и в статусе Утвержден или Выполняется у дочерних ДИ хранения отгрузки). При невыполнении условия по статусам не выполнять консолидацию.
    // Видимо проверка нужна только если заполнен склад отгрузки.
    if (baseDoc.getShippingStockNode() != null) {
      List<TransportationDocumentEntity> allDocs = new ArrayList<>(docs);
      allDocs.add(baseDoc);
      List<LeverageDocumentEntity> allChildDocs = allDocs.stream()
        .map(LeverageDocumentEntity::getChildDocuments).filter(Objects::nonNull).flatMap(Set::stream)
        .filter(doc -> LeverageDocument.DOCUMENT_TYPE.SH.equals(doc.getDocumentType()))
        .collect(Collectors.toList());
      if (!allChildDocs.isEmpty()) {
        Set<Long> allChildDocParentIds = allChildDocs.stream().map(doc -> doc.getParentDocument().getId()).collect(Collectors.toSet());
        if (allDocs.size() != allChildDocParentIds.size()) {
          usr.createMessage(UserMessageLevel.WARN,
            "Консолидация не проведена. " +
              "У всех ДИ транспортировки должны быть созданы ДИ хранения или " +
              "у всех ДИ транспортировки должны отсутствовать ДИ хранения.");
          return;
        }
      }
      boolean err = allDocs.stream().anyMatch(doc -> !doc.getStatus().getIsApproved());
      err = !err && allChildDocs.stream()
        .anyMatch(doc -> doc.getStatus() == null || (!doc.getStatus().getIsApproved() && !doc.getStatus().getIsProcessing()));
      if (err) {
        usr.createMessage(UserMessageLevel.WARN,
          "Консолидация не проведена. " +
            "Для консолидации ДИ транспортировки должны иметь статус \"Ожидание этапа\" или \"Отгрузка\", " +
            "ДИ хранения не должны быть выполнены.");
        return;
      }
//      err = !allChildDocs.isEmpty() && allChildDocs.stream().noneMatch(doc -> doc.getParentDocument().getId().equals(documentId));
//      if (err) {
//        usr.createMessage(UserMessageLevel.WARN,
//          "Консолидация не проведена. " +
//            "Для консолидируемых ДИ существуют дочерние ДИ хранения, а у базового нет дочерних ДИ.");
//        return;
//      }
    }
    // Постановка: Разрешить консолидацию нескольких ДИ транспортировки с одинаковым складом поставки с дочерними ДИ
    //   хранения поставки или без них (на шагах Ожидание этапа и Отгрузка (в статусе Утвержден) у ДИ Транспортировка
    //   и в статусе Утвержден у дочерних ДИ хранения поставки). При невыполнении условия по статусам не выполнять консолидацию.
    // Видимо проверка нужна только если заполнен склад поставки.
    if (baseDoc.getStoringStockNode() != null) {
      List<TransportationDocumentEntity> allDocs = new ArrayList<>(docs);
      allDocs.add(baseDoc);
      List<LeverageDocumentEntity> allChildDocs = allDocs.stream()
        .map(LeverageDocumentEntity::getChildDocuments).filter(Objects::nonNull).flatMap(Set::stream)
        .filter(doc -> LeverageDocument.DOCUMENT_TYPE.ST.equals(doc.getDocumentType()))
        .collect(Collectors.toList());
      if (!allChildDocs.isEmpty()) {
        Set<Long> allChildDocParentIds = allChildDocs.stream().map(doc -> doc.getParentDocument().getId()).collect(Collectors.toSet());
        if (allDocs.size() != allChildDocParentIds.size()) {
          usr.createMessage(UserMessageLevel.WARN,
            "Консолидация не проведена. " +
              "У всех ДИ транспортировки должны быть созданы ДИ хранения или " +
              "у всех ДИ транспортировки должны отсутствовать ДИ хранения.");
          return;
        }
      }
      boolean err = allDocs.stream().anyMatch(doc -> !doc.getStatus().getIsApproved());
      err = !err && allChildDocs.stream()
        .anyMatch(doc -> doc.getStatus() == null || !doc.getStatus().getIsApproved());
      if (err) {
        usr.createMessage(UserMessageLevel.WARN,
          "Консолидация не проведена. " +
            "Для консолидации ДИ транспортировки должны иметь статус \"Ожидание этапа\" или \"Отгрузка\", " +
            "ДИ хранения не должны быть выполнены или в работе.");
        return;
      }
//      err = !allChildDocs.isEmpty() && allChildDocs.stream().noneMatch(doc -> doc.getParentDocument().getId().equals(documentId));
//      if (err) {
//        usr.createMessage(UserMessageLevel.WARN,
//          "Консолидация не проведена. " +
//            "Для консолидируемых ДИ существуют дочерние ДИ хранения, а у базового нет дочерних ДИ.");
//        return;
//      }
    }

    // Перенос строк в базовый документ
    List<Long> docIds = docs.stream().map(EntityBase::getId).distinct().collect(Collectors.toList());
    List<Long> unprocessedDocIds = new ArrayList<>(documentIds);
    unprocessedDocIds.removeAll(docIds);
    unprocessedDocIds.remove(documentId);
    // Определим требуемый статус плеча по существующим плечам базового документа
    // TODO использовать более надежный способ определения статуса плеч через шаг документа,
    //  либо менять статусы плеч через откат-накат шагов документа
    List<JobStepEntity> jsOldList = baseDoc.getLeverages().stream()
      .map(JobComponentLogisticEntity::getFirstJobstep).filter(Objects::nonNull)
      .collect(Collectors.toList());
    StatusEntity toStatus = jsOldList.stream().map(JobStepEntity::getStatus).filter(Objects::nonNull).findAny().orElse(null);
    LocalDateTime datePromisedEnd = jsOldList.stream().map(JobStepEntity::getDatePromisedEnd).filter(Objects::nonNull).findAny().orElse(null);
    boolean resetShipperContact = false;
    boolean resetShipperEmail = false;
    boolean resetShipperPhone = false;
    boolean resetReceiverContact = false;
    boolean resetReceiverEmail = false;
    boolean resetReceiverPhone = false;
    for (TransportationDocumentEntity doc : docs) {
      if (doc.getLines() != null) {
        for (LeverageDocumentLineEntity line : doc.getLines()) {
          line.setDocument(baseDoc);

          JobComponentLogisticEntity jcl = line.getJobComponentLogistic();
          if (jcl != null) {
            // Обновить договор в плечах, т.к. может отличаться от базового ДИ
            jcl.setContract(baseDoc.getContract());
            jcl.setContractor(baseDoc.getContractor());
            jcl.setContractorContact(baseDoc.getContractorContact());
            // Привести статус плеч в соответствие с шагом документа
            if (jcl.getFirstJobstep() != null) {
              JobStepEntity js = jcl.getFirstJobstep();
              if (toStatus != null) {
                js.setStatus(toStatus);
              }
              if (!Objects.equals(js.getDatePromisedEnd(), datePromisedEnd)) {
                js.setDatePromisedEnd(datePromisedEnd);
              }
            }

            resetShipperContact = resetShipperContact ||
              (baseDoc.getShipperContact() != null && !Objects.equals(baseDoc.getShipperContact(), jcl.getShipperContact()));
            resetShipperEmail = resetShipperEmail || (baseDoc.getShipperEmails() != null && !baseDoc.getShipperEmails().isEmpty() &&
              !toHashSet(baseDoc.getShipperEmails()).equals(toHashSet(jcl.getShipperEmails())));
            resetShipperPhone = resetShipperPhone || (baseDoc.getShipperPhones() != null && !baseDoc.getShipperPhones().isEmpty() &&
              !toHashSet(baseDoc.getShipperPhones()).equals(toHashSet(jcl.getShipperPhones())));
            resetReceiverContact = resetReceiverContact ||
              (baseDoc.getReceiverContact() != null && !Objects.equals(baseDoc.getReceiverContact(), jcl.getReceiverContact()));
            resetReceiverEmail = resetReceiverEmail || (baseDoc.getReceiverEmails() != null && !baseDoc.getReceiverEmails().isEmpty() &&
              !toHashSet(baseDoc.getReceiverEmails()).equals(toHashSet(jcl.getReceiverEmails())));
            resetReceiverPhone = resetReceiverPhone || (baseDoc.getReceiverPhones() != null && !baseDoc.getReceiverPhones().isEmpty() &&
              !toHashSet(baseDoc.getReceiverPhones()).equals(toHashSet(jcl.getReceiverPhones())));
          }
        }
      }
    }

    // Обнуление данных грузоотправителя и/или грузополучателя при несовпадении этих данных в плечах
    boolean updateDoc = resetShipperContact || resetShipperEmail || resetShipperPhone ||
      resetReceiverContact || resetReceiverEmail || resetReceiverPhone;
    if (updateDoc) {
      TransportationDocument doc = findByID(TransportationDocument.class, documentId);
      doc.shipperContact_id = resetShipperContact ? null : doc.shipperContact_id;
      doc.shipperEmails_ids = resetShipperEmail ? null : doc.shipperEmails_ids;
      doc.shipperPhones_ids = resetShipperPhone ? null : doc.shipperPhones_ids;
      doc.receiverContact_id = resetReceiverContact ? null : doc.receiverContact_id;
      doc.receiverEmails_ids = resetReceiverEmail ? null : doc.receiverEmails_ids;
      doc.receiverPhones_ids = resetReceiverPhone ? null : doc.receiverPhones_ids;
      res = doc.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }

    // Консолидация дочерних документов хранения в дочерний для базового ДИ
    if (baseDoc.getChildDocuments() != null && !baseDoc.getChildDocuments().isEmpty()) {
      // Дочерние ДИ хранения отгрузки
      self.consolidateChildShipmentDocuments(documentId, docIds, usr);
      // Дочерние ДИ хранения поставки
      self.consolidateChildStoringDocuments(documentId, docIds, usr);
    }

    // Перенос услуг
    moveDocServicesToDoc(documentId, docIds);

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
      if (LeverageDocument.needObsoleteDocument(docId, entityManager)) {
        Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE);
        Long toStepId = serviceLeverageDocument.getWorkflowStepId(docId, statusObsoleteId);
        if (toStepId == null) {
          StatusEntity status = entityManager.find(StatusEntity.class, statusObsoleteId);
          String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", status.getName());
          throw new ApplicationException(msg);
        }
        Locale locale = HttpRequestHelper.getCurrentLocale();
        appContext.publishEvent(new TransactionAfterCommitEvent(() -> {
          try {
            wfService.changeStep(TransportationDocumentEntity.class, docId, toStepId, null, null, false, locale);
          } catch (Exception e) {
            usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
          }
        }));
      } else {
        StormCache.remove(TransportationDocument.class, docId);
        TransportationDocument doc = findByID(TransportationDocument.class, docId);
        res = doc.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }

    if (unprocessedDocIds.isEmpty()) {
      usr.createMessage(UserMessageLevel.INFO, "Консолидация прошла успешно");
      return;
    }
    String docCodes = docIds.stream()
      .map(allDocsMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    String msg = String.format("Документы %s были консолидированы.", docCodes);
    usr.createMessage(UserMessageLevel.INFO, msg);
    docCodes = unprocessedDocIds.stream()
      .map(allDocsMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    msg = String.format("Документы %s не подпадают под правила консолидации.", docCodes);
    usr.createMessage(UserMessageLevel.WARN, msg);
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void moveTransportationDocumentLinesToNewDoc(List<TransportationDocumentLine> lines, UserBase usr, boolean consolidate) {
    if (lines == null || lines.isEmpty()) {
      return;
    }
    List<Long> jcIds = new ArrayList<>();
    for (TransportationDocumentLine line : lines) {
      jcIds.add(line.jobcomponent_id);
      StormResult res = line.delete(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
    appContext.publishEvent(new TransactionAfterCommitEvent(() -> {
      List<TransportationLog> leverages = asList(TransportationLog.class, usr, "",
        new Search().in("id", jcIds));
      if (consolidate) {
        self.createTransportationDocuments(leverages, usr);
      } else {
        for (TransportationLog leverage : leverages) {
          self.createTransportationDocuments(Arrays.asList(leverage), usr);
        }
      }
    }));
  }

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void createMultipurposeHaulDocument(MultipurposeHaulLog model, UserBase usr) {
    if (model == null) {
      return;
    }
    self.createMultipurposeHaulDocuments(Collections.singletonList(model), usr);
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
    List<MultipurposeHaulLog> leverages = models.stream()
      .filter(l -> StringUtils.isBlank(l.document_ids))
      .filter(l -> l.logisticsorder_id != null)
      .filter(l -> {
        LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, l.logisticsorder_id);
        return lo != null && lo.getStatus() != null && (lo.getStatus().getIsApproving() || lo.getStatus().getIsProcessing());
      })
      .collect(Collectors.toList());
    if (leverages.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN, "Статус логистической заявки плеч на равен \"Согласование\" или \"Выполняется\".");
      return;
    }
    Long employeeId;
    if (usr != null) {
      User user = StormEntity.findByIDRO(User.class, usr.id);
      if (user != null) {
        employeeId = user.employee_id;
        if (employeeId != null) {
          models.stream()
            .map(l -> entityManager.find(TransportationLogViewEntity.class, l.id))
            .filter(l
              -> l != null
              && l.getJobComponentLogistic() != null
              && l.getJobComponentLogistic().getForeman() != null
              && !l.getJobComponentLogistic().getForeman().getId().equals(employeeId)
            )
            .findAny().ifPresent(l -> {
                throw new ApplicationException("Внимание! Недостаточно прав для изменения ответственного.");
              }
            );
        }
      } else {
        employeeId = null;
      }
    } else {
      employeeId = null;
    }
    leverages = leverages.stream()
      .filter(l -> l.status_id != null)
      .filter(l -> {
        StatusEntity status = entityManager.find(StatusEntity.class, l.status_id);
        return status != null && (status.getIsApproving() || status.getIsStopped());
      })
      .collect(Collectors.toList());
    if (leverages.isEmpty()) {
      if (usr != null) {
        usr.createMessage(UserMessageLevel.WARN, LangRU.get(AbstractLeverageLog.ERR_LEVERAGE_STATUS));
      }
      return;
    }
    Map<MhDocAggregator, List<MultipurposeHaulLog>> aggMap = leverages.stream().collect(Collectors.groupingBy(MhDocAggregator::new));

//TODO вернуть после настройки матрицы статусов    Long docInitStatusId = stService.getInitStatusId(StatusAllowed.ENTITY_NAME_MULTIPURPOSEHAULDOCUMENT, usr);
    Long docInitStatusId = StormCache.findIDByStr(Status.class, Status.APPROVED);
    if (docInitStatusId == null) {
      throw new ApplicationException("Для документов исполнения универсального плеча не настроена матрица допустимых переходов статусов.");
    }
    Long lvStatusId = stService.getApprovedStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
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
        Long foremanId = leverage0.foreman_id != null ? leverage0.foreman_id : employeeId;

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
        doc.foreman_id = foremanId;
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

        MultipurposeHaulDocumentEntity document = entityManager.getReference(MultipurposeHaulDocumentEntity.class, doc.id);

        List<Long> jclIds = leverageList.parallelStream().map(s -> s.jobComponentLogistic_id).collect(Collectors.toList());
        for (Long jclId : jclIds) {
          // Добавить строку документа
          JobComponentLogisticEntity jcl = entityManager.find(JobComponentLogisticEntity.class, jclId);
          if (jcl != null) {
            LeverageDocumentLineEntity line = new LeverageDocumentLineEntity();
            line.setDocument(document);
            line.setJobComponentLogistic(jcl);
            entityManager.persist(line);
            // Изменить статус плеча заявки
            JobStepEntity js = jcl.getFirstJobstep();
            if (lvStatus != null && js != null) {
              js.setStatus(lvStatus);
            }
            // Синхронизировать договор в плече заявки с ДИ
            if (jcl.getContract() == null && subAggregator.contract_id != null) {
              jcl.setContract(entityManager.getReference(ContractEntity.class, subAggregator.contract_id));
            }
            if (jcl.getForeman() == null && employeeId != null) {
              jcl.setForeman(entityManager.getReference(EmployeeEntity.class, employeeId));
              JobComponentEntity jc = jcl.getJobcomponent();
              MlmNodeEntity mlmNode = getMlmNodeByForeman(jcl.getForeman().getId());
              if (mlmNode != null) {
                if (js != null) {
                  js.setMlmNode(mlmNode);
                }
                if (jc != null) {
                  jc.setFirstJobStepMlmNode(mlmNode);
                  jc.setLastJobStepMlmNode(mlmNode);
                }
              }
              if (jc != null) {
                // Отправить сообщение о назначении ответственным за плечо заявки
                self.messageToForeman(jc.getId(), null, employeeId, usr);
              }
            }
            // Изменить шаг РП заявки
            logisticsOrderService.changeWorkflowStepByLeveragesStatus(jcl.getLogisticsOrder().getId());
          }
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
          docPck.totalServicesAmountBasicCurrency = null;
          docPck.totalServicesAmount = null;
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
    Map<Long, MultipurposeHaulDocumentEntity> allDocsMap = entityManager
      .createQuery("select e from MultipurposeHaulDocumentEntity e where e.id in (:ids)", MultipurposeHaulDocumentEntity.class)
      .setParameter("ids", documentIds)
      .getResultStream().collect(Collectors.toMap(MultipurposeHaulDocumentEntity::getId, Function.identity()));
    List<MultipurposeHaulDocumentEntity> docs = allDocsMap.values().stream()
      .filter(doc -> !documentId.equals(doc.getId()))
      .filter(doc -> doc.getStatus() != null && (doc.getStatus().getIsApproved() || doc.getStatus().getIsProcessing()))
      .filter(doc -> Objects.equals(doc.getReceiver(), baseDoc.getReceiver()))
      .filter(doc -> Objects.equals(doc.getReceiverAddress(), baseDoc.getReceiverAddress()))
      .filter(doc -> Objects.equals(doc.getContractor(), baseDoc.getContractor()))
      .filter(doc -> {
          if (doc.getContract() == null || baseDoc.getContract() == null || doc.getContract().equals(baseDoc.getContract())) {
            return true;
          }
          ContractEntity contract = doc.getContract();
          return Objects.equals(contract.getView().getRootContract(), baseDoc.getContract().getView().getRootContract());
        }
      )
      .collect(Collectors.toList());
    if (docs.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не проведена, нет ни одного документа исполнения, подпадающего под правила консолидации.");
      return;
    }

    StormResult res;

    // Перенос строк в базовый документ
    List<Long> docIds = docs.stream().map(EntityBase::getId).distinct().collect(Collectors.toList());
    List<Long> unprocessedDocIds = new ArrayList<>(documentIds);
    unprocessedDocIds.removeAll(docIds);
    unprocessedDocIds.remove(documentId);
    // Определим требуемый статус плеча по существующим плечам базового документа
    // TODO использовать более надежный способ определения статуса плеч через шаг документа,
    //  либо менять статусы плеч через откат-накат шагов документа
    List<JobStepEntity> jsOldList = baseDoc.getLeverages().stream()
      .map(JobComponentLogisticEntity::getFirstJobstep).filter(Objects::nonNull)
      .collect(Collectors.toList());
    StatusEntity toStatus = jsOldList.stream().map(JobStepEntity::getStatus).filter(Objects::nonNull).findAny().orElse(null);
    LocalDateTime datePromisedEnd = jsOldList.stream().map(JobStepEntity::getDatePromisedEnd).filter(Objects::nonNull).findAny().orElse(null);
    for (MultipurposeHaulDocumentEntity doc : docs) {
      if (doc.getLines() != null) {
        for (LeverageDocumentLineEntity line : doc.getLines()) {
          line.setDocument(baseDoc);
//          MultipurposeHaulDocumentLine mhl = dataSource.entity2Model(line, MultipurposeHaulDocumentLine.class, null, null, entityManager);
//          mhl.document_id = baseDoc.getId();
//          res = mhl.save(usr, true, false, null);
//          if (!res.wasSuccessful()) {
//            throw new ApplicationException(res.getLastMessage());
//          }

          JobComponentLogisticEntity leverage = line.getJobComponentLogistic();
          if (leverage != null) {
            // Обновить договор в плечах, т.к. может отличаться от базового ДИ
            leverage.setContract(baseDoc.getContract());
            // Привести статус плеч в соответствие с шагом документа
            if (leverage.getFirstJobstep() != null) {
              JobStepEntity js = leverage.getFirstJobstep();
              if (toStatus != null) {
                js.setStatus(toStatus);
              }
              if (!Objects.equals(js.getDatePromisedEnd(), datePromisedEnd)) {
                js.setDatePromisedEnd(datePromisedEnd);
              }
            }
          }
        }
      }
    }

    // Перенос услуг
    moveDocServicesToDoc(documentId, docIds);

    // Удаление документов
    int lastNumber = 1;
    List<LeverageDocumentPackageEntity> baseLpd = baseDoc.getLeverageDocumentPackages();
    if (!baseLpd.isEmpty()) {
      lastNumber = baseLpd.get(baseDoc.getLeverageDocumentPackages().size() - 1).getNumber() + 1;
    }
    for (Long docId : docIds) {
      // перенос тары
      MultipurposeHaulDocumentEntity cDoc = entityManager.find(MultipurposeHaulDocumentEntity.class, docId);
      for (LeverageDocumentPackageEntity lpd : cDoc.getLeverageDocumentPackages()) {
        if (baseLpd.stream().anyMatch(pack
          -> Objects.equals(pack.getLogisticsOrder(), lpd.getLogisticsOrder())
          && Objects.equals(pack.getCode(), lpd.getCode()))) {
          continue;
        }
        lpd.setDocument(baseDoc);
        lpd.setNumber(lastNumber);
        lastNumber = lastNumber + 1;
      }

      if (LeverageDocument.needObsoleteDocument(docId, entityManager)) {
        Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE);
        Long toStepId = serviceLeverageDocument.getWorkflowStepId(docId, statusObsoleteId);
        if (toStepId == null) {
          StatusEntity status = entityManager.find(StatusEntity.class, statusObsoleteId);
          String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", status.getName());
          throw new ApplicationException(msg);
        }
        Locale locale = HttpRequestHelper.getCurrentLocale();
        appContext.publishEvent(new TransactionAfterCommitEvent(() -> {
          try {
            wfService.changeStep(MultipurposeHaulDocumentEntity.class, docId, toStepId, null, null, false, locale);
          } catch (Exception e) {
            usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
          }
        }));
      } else {
        StormCache.remove(MultipurposeHaulDocument.class, docId);
        MultipurposeHaulDocument doc = findByID(MultipurposeHaulDocument.class, docId);
        res = doc.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }

    if (unprocessedDocIds.isEmpty()) {
      usr.createMessage(UserMessageLevel.INFO, "Консолидация прошла успешно");
      return;
    }
    String docCodes = docs.stream()
      .map(allDocsMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    String msg = String.format("Документы %s были консолидированы.", docCodes);
    usr.createMessage(UserMessageLevel.INFO, msg);
    docCodes = unprocessedDocIds.stream()
      .map(allDocsMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    msg = String.format("Документы %s не подпадают под правила консолидации.", docCodes);
    usr.createMessage(UserMessageLevel.WARN, msg);
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void moveMultipurposeHaulDocumentLinesToNewDoc(List<MultipurposeHaulDocumentLine> lines, UserBase usr) {
    if (lines == null || lines.isEmpty()) {
      return;
    }
    List<Long> ids = lines.stream().map(line -> line.jobcomponent_id).collect(Collectors.toList());
    for (MultipurposeHaulDocumentLine line : lines) {
      StormResult res = line.delete(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
    appContext.publishEvent(new TransactionAfterCommitEvent(()->{
      List<MultipurposeHaulLog> leverages = asList(MultipurposeHaulLog.class, usr, "", new Search().in("id", ids));
      self.createMultipurposeHaulDocuments(leverages, usr);
    }));
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void setStoringLeveragesToApprovedStatus(List<StoringLog> models, UserBase usr) {
    if (models == null || models.isEmpty()) {
      return;
    }
    Long approvedStatusId = stService.getApprovedStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    if (approvedStatusId == null) {
      throw new ApplicationException("Для логистических заходов не настроена матрица допустимых переходов статусов.");
    }
    User user = findByIDRO(User.class, usr.id);
    models.stream()
      .filter(l -> StringUtils.isBlank(l.document_ids))
      .filter(l -> l.logisticsorder_id != null)
      .filter(l -> {
        LogisticsOrderEntity lo = entityManager.find(LogisticsOrderEntity.class, l.logisticsorder_id);
        return lo != null && lo.getStatus() != null && (lo.getStatus().getIsApproving() || lo.getStatus().getIsProcessing());
      })
      .filter(l -> l.status_id != null)
      .filter(l -> {
        StatusEntity status = entityManager.find(StatusEntity.class, l.status_id);
        return status != null && (status.getIsApproving() || status.getIsStopped());
      })
      .forEach(l -> {
          if (STORING.name().equals(l.leverageType)) {
            if (l.foreman_id == null || l.contract_id == null || l.contractorContact_id == null) {
              throw new ApplicationException("Необходимо заполнить значение атрибутов Ответственный исполнитель, Договор хранения, Контакт хранителя.");
            }
            l.foreman_id = user.employee_id;
          }
          l.status_id = approvedStatusId;
          StormResult res = l.save(usr, true, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
      );
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void createStoringDocumentsFromTransportDoc(Long fromDocumentId, UserBase usr) {
    LeverageDocumentEntity fromDocument = null;
    if (ScmoTools.isNotEmptyId(fromDocumentId)) {
      fromDocument = entityManager.find(LeverageDocumentEntity.class, fromDocumentId);
    }
    if (fromDocument == null) {
      return;
    }
    // Правила консолидации:
    // У плеч должны совпадать контрагент-грузоотправитель, адрес отгрузки, контрагент-исполнитель.
    // Контракты, указанные в плечах должны совпадать, или плечи должны иметь одинаковое значение атрибута "Головной контракт",
    // или один из договоров в плечах является Головным контрактом к договорам в остальных плечах,
    // или у как минимум у одного плеча контракт с Исполнителем указан, а в остальных контракт не указан.
    // Плечи с пустыми атрибутами исполнитель/контракт консолидируются с плечом с заполненными атрибутами с самой ранней ПД начала.
    // Если консолидированы плечи с разными контрактами, в ДИ в таком случае прописывать "Головной контракт".
    Map<StDocAggregator, List<TransportationLogViewEntity>> aggMap = fromDocument.getLeverages().stream()
      .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
      .map(JobComponentEntity::getParentJobComponent).filter(Objects::nonNull)
      .map(pjc -> entityManager.find(TransportationLogViewEntity.class, pjc.getId())).filter(Objects::nonNull)
      .filter(v -> v.getJobComponentLogistic() != null && v.getLogisticsorder() != null)
      .filter(v -> v.getItemLogistic() != null && v.getItemLogistic().getServiceType() != null)
      .filter(v -> STORING.equals(v.getItemLogistic().getServiceType().getLeverageType()))
      .collect(Collectors.groupingBy(StDocAggregator::new));
    if (aggMap.isEmpty()) {
      return;
    }

//TODO вернуть после настройки матрицы статусов    Long docInitStatusId = stService.getInitStatusId(StatusAllowedStoringDocument.class, usr);
    Long docInitStatusId = StormCache.findIDByStr(Status.class, Status.APPROVED);
    if (docInitStatusId == null) {
      throw new ApplicationException("Для документов исполнения хранения не настроена матрица допустимых переходов статусов.");
    }
    Long lvStatusId = stService.getApprovedStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
    StatusEntity lvStatus = null;
    if (lvStatusId != null) {
      lvStatus = entityManager.find(StatusEntity.class, lvStatusId);
    }

    Long workflowId = wfService.getDefaultWorkflow(StoringDocument.class);

    for (StDocAggregator aggregator : aggMap.keySet()) {
      Map<StDocSubAggregator, List<TransportationLogViewEntity>> aggSubMap = aggMap.get(aggregator).stream()
        .collect(Collectors.groupingBy(StDocSubAggregator::new));
      List<StDocSubAggregator> subAggs = aggSubMap.keySet().stream()
        .sorted(Comparator
          .comparing(agg -> ((StDocSubAggregator) agg).getContractor_id() == null) //сначала не NULL
          .thenComparing(agg -> ((StDocSubAggregator) agg).getContract_id() == null) //сначала не NULL
          .thenComparing(agg -> aggSubMap.get(agg).stream()
              .map(TransportationLogViewEntity::getDateStart).filter(Objects::nonNull).min(LocalDateTime::compareTo).orElse(null),
            Comparator.nullsLast(Comparator.naturalOrder()))
        )
        .collect(Collectors.toList());
      for (StDocSubAggregator subAggregator : subAggs) {
        List<TransportationLogViewEntity> leverageList = aggSubMap.get(subAggregator);
        if (leverageList.isEmpty()) { //из этого ДИ уже забрали все плечи с пустым атрибутом контракт
          continue;
        }
        // Заберем в этот ДИ плечи с пустым атрибутом контракт
        if (subAggregator.getContract_id() != null) {
          subAggs.stream()
            .filter(agg -> agg.getContract_id() == null)
            .forEach(agg -> {
//              List<TransportationLogViewEntity> lst = aggSubMap.get(agg);
//              leverageList.addAll(lst);
//              lst.clear();
              leverageList.addAll(aggSubMap.get(agg));
              aggSubMap.put(agg, new ArrayList<>());
            });
        }

//        long cntContracts = leverageList.stream()
//          .map(l -> getEntityId(l.getJobComponentLogistic().getContract())).filter(Objects::nonNull).distinct().count();
        TransportationLogViewEntity leverage0 = leverageList.get(0);

        StoringDocument doc = new StoringDocument();
        doc.shipper_id = subAggregator.getShipper_id();
        doc.shipperAddress_id = subAggregator.getShipperAddress_id();
        doc.stockNode_id = subAggregator.getStockNode_id();
        doc.contractor_id = subAggregator.getContractor_id();
//        doc.contract_id = cntContracts == 1 ? getEntityId(leverage0.getJobComponentLogistic().getContract()) : subAggregator.getContract_id();
        doc.contract_id = subAggregator.getContract_id();
        doc.contractorContact_id = getEntityId(leverage0.getJobComponentLogistic().getContractorContact());
        doc.foreman_id = getEntityId(leverage0.getJobComponentLogistic().getForeman());
        doc.status_id = docInitStatusId;
        doc.parentDocument_id = fromDocumentId;
        doc.driverContact_id = getEntityId(fromDocument.getDriverContact());
        doc.driverPhone = fromDocument.getDriverPhone();
        doc.driverPhones_ids = fromDocument.getDriverPhones() != null
          ? fromDocument.getDriverPhones().parallelStream()
          .map(EntityBase::getId).map(Object::toString)
          .sorted().collect(Collectors.joining(LINKED_DELIM))
          : STR_EMPTY;
        doc.transportfleet_id = getEntityId(fromDocument.getTransportfleet());
//        doc.waybill = fromDocument.getStormSingleString();
//        doc.contractorOrderNumber = fromDocument.getStormSingleString();
        if (workflowId != null) {
          doc.workflowStep_workflow_id = workflowId;
          doc.workflowStep_id = wfService.getFirstStep(workflowId);
        }
        fillStoringDocumentExtData(doc);
        StormResult res = doc.save(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }

        StoringDocumentEntity document = entityManager.getReference(StoringDocumentEntity.class, doc.id);

        for (TransportationLogViewEntity leverage : leverageList) {
          JobComponentLogisticEntity jcl = leverage.getJobComponentLogistic();
          // Добавить строку документа
          LeverageDocumentLineEntity line = new LeverageDocumentLineEntity();
          line.setDocument(document);
          line.setJobComponentLogistic(jcl);
          entityManager.persist(line);

          if (jcl.getContract() == null && subAggregator.contract_id != null) {
            ContractEntity contract = entityManager.find(ContractEntity.class, subAggregator.contract_id);
            jcl.setContract(contract);
          }
          if (lvStatus != null && jcl.getFirstJobstep() != null) {
            JobStepEntity js = jcl.getFirstJobstep();
            js.setStatus(lvStatus);
          }
//TODO уточнить необходимость          logisticsOrderService.changeWorkflowStepByLeveragesStatus(getEntityId(leverage.getLogisticsorder())); // Изменить шаг РП заявки
        }
        // Заполнение тарных мест из заявок
        List<Long> loIds = leverageList.stream()
          .map(l -> getEntityId(l.getLogisticsorder())).filter(Objects::nonNull)
          .distinct().collect(Collectors.toList());
        List<LogisticsOrderPackages> pckList = asList(LogisticsOrderPackages.class, null, "",
          new Search().in("!logisticsorder_id", loIds));
        int lastNumber = 0;
        for (LogisticsOrderPackages loPck : pckList) {
          LeverageDocumentPackage docPck = copyEntity(loPck, new LeverageDocumentPackage(), mef -> true);
          docPck.document_id = doc.id;
          docPck.logisticsorderPackage_id = loPck.id;
          docPck.totalServicesAmountBasicCurrency = null;
          docPck.totalServicesAmount = null;
          docPck.number = ++lastNumber;
          res = docPck.save(usr, false, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
      }
    }
  }

  /**
   * Точка расширения для дополнительной логики заполнения модели документа исполнения поступления на СВХ
   *
   * @param doc модель ДИ для заполнения
   */
  protected void fillStoringDocumentExtData(StoringDocument doc) {
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void deleteStoringDocumentsFromTransportDoc(Long fromDocumentId, UserBase usr) {
    if (ScmoTools.isEmptyId(fromDocumentId)) {
      return;
    }
    List<StoringDocumentEntity> docs = entityManager
      .createQuery("select e from StoringDocumentEntity e " +
        "where e.parentDocument.id = :docId", StoringDocumentEntity.class)
      .setParameter("docId", fromDocumentId)
      .getResultList();
    if (docs.isEmpty()) {
      return;
    }
    docs.stream()
      .map(StoringDocumentEntity::getLeverages).flatMap(List::stream)
      .map(JobComponentLogisticEntity::getShipmentDocument).filter(Objects::nonNull)
      .findAny().ifPresent(s -> {
        throw new ApplicationException("Нельзя откатить документ исполнения Получения, пока существует документ исполнения Отгрузки.");
      });
    List<StoringDocumentEntity> wrongStepDocs = docs.stream()
      .filter(doc -> {
        if (doc.getWorkflowStep() == null || doc.getWorkflowStep().getWorkflow() == null) {
          return false;
        }
        Long wfFirstStepId = wfService.getFirstStep(doc.getWorkflowStep().getWorkflow().getId());
        return !Objects.equals(wfFirstStepId, doc.getWorkflowStep().getId());
      })
      .collect(Collectors.toList());
    if (!wrongStepDocs.isEmpty()) {
      String docCodes = wrongStepDocs.stream()
        .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
        .distinct().sorted().collect(Collectors.joining(STR_COMMA_SPACE));
      throw new ApplicationException(String.format(
        "Необходимо перевести связанные Документы Исполнения Хранения %s на первый шаг Рабочего процесса.", docCodes));
    }
    for (StoringDocumentEntity doc : docs) {
      if (LeverageDocument.needObsoleteDocument(doc.getId(), entityManager)) {
        Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE);
        Long toStepId = serviceLeverageDocument.getWorkflowStepId(doc.getId(), statusObsoleteId);
        if (toStepId == null) {
          StatusEntity status = entityManager.find(StatusEntity.class, statusObsoleteId);
          String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", status.getName());
          throw new ApplicationException(msg);
        }
        Locale locale = HttpRequestHelper.getCurrentLocale();
        appContext.publishEvent(new TransactionAfterCommitEvent(() -> {
          try {
            wfService.changeStep(StoringDocumentEntity.class, doc.getId(), toStepId, null, null, false, locale);
          } catch (Exception e) {
            usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
          }
        }));
      } else {
        StoringDocument storingDocument = dataSource.entity2Model(doc, StoringDocument.class, null, null, entityManager);
        StormResult res = storingDocument.delete(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void consolidateChildStoringDocuments(Long parentDocumentId, List<Long> parentDocIds, UserBase usr) {
    if (ScmoTools.isEmptyId(parentDocumentId) || parentDocIds == null || parentDocIds.isEmpty()) {
      return;
    }
    TransportationDocumentEntity document = entityManager.find(TransportationDocumentEntity.class, parentDocumentId);
    if (document == null) {
      return;
    }
    List<Long> allParentDocIds = new ArrayList<>(parentDocIds);
    allParentDocIds.add(parentDocumentId);
    List<StoringDocumentEntity> allDocs = entityManager
      .createQuery("select e from StoringDocumentEntity e where e.parentDocument.id in (:ids)", StoringDocumentEntity.class)
      .setParameter("ids", allParentDocIds)
      .getResultList();
    if (allDocs.isEmpty()) {
      return;
    }
    Map<StDocSubAggregator, List<StoringDocumentEntity>> allDocsMap = allDocs.stream().collect(Collectors.groupingBy(StDocSubAggregator::new));
    for (StDocSubAggregator subAggregator : allDocsMap.keySet()) {
      List<StoringDocumentEntity> docs = allDocsMap.get(subAggregator);
      List<Long> childDocsIds = docs.stream().map(EntityBase::getId).collect(Collectors.toList());
      Long baseChildDocId = docs.stream()
        .filter(doc -> parentDocumentId.equals(doc.getParentDocument().getId()))
        .map(EntityBase::getId)
        .findAny().orElse(null);
      if (baseChildDocId != null) {
        if (docs.size() == 1) {
          continue; //под данные правила консолидации попадает только базовый дочерний ДИ, значит консолидировать нечего
        }
        // Если в родительском ДИ есть подходящий дочерний, то консолидируем другие дочерние в него
        self.consolidateStoringDocuments(baseChildDocId, childDocsIds, usr);
      } else {
        // Если в родительском ДИ нет подходящего дочернего, то берем первый попавшийся и консолидируем в него
        StoringDocumentEntity baseChildDoc = docs.get(0);
        baseChildDocId = baseChildDoc.getId();
        baseChildDoc.setParentDocument(document);
        self.consolidateStoringDocuments(baseChildDocId, childDocsIds, usr);
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void consolidateStoringDocuments(Long documentId, List<Long> documentIds, UserBase usr) {
/*
  //TODO код не рабочий, починить !!! Рефактор ДИ (связь ДИ - плечо Заявки "много ко многим")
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
    List<JobLeverage> leverages = asStream(JobLeverage.class, usr, "",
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
    docIds = new ArrayList<>(); //поломано для компиляции. TODO вернуть и доработать: leverages.stream().map(l -> l.document_id).distinct().collect(Collectors.toList());
    List<Long> unprocessedDocIds = new ArrayList<>(documentIds);
    unprocessedDocIds.remove(documentId);
    unprocessedDocIds.removeAll(docIds);
    // Определим требуемый статус плеча по существующим плечам базового документа
    // TODO использовать более надежный способ определения статуса плеч через шаг документа,
    //  либо менять статусы плеч через откат-накат шагов документа
    List<JobStepEntity> jsOldList = baseDoc.getLeverages().stream()
      .map(JobComponentLogisticEntity::getFirstJobstep).filter(Objects::nonNull)
      .collect(Collectors.toList());
    StatusEntity toStatus = jsOldList.stream().map(JobStepEntity::getStatus).filter(Objects::nonNull).findAny().orElse(null);
    LocalDateTime datePromisedEnd = jsOldList.stream().map(JobStepEntity::getDatePromisedEnd).filter(Objects::nonNull).findAny().orElse(null);
    for (JobLeverage leverage : leverages) {
//      leverage.document_id = documentId;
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
      .createQuery("select distinct e.document from JobComponentLogisticEntity e where e.document.id in (:ids)", LeverageDocumentEntity.class) //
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
        LogisticDefaults defaults = LogisticDefaults.obtainRO();
        if (defaults != null && service.getService2Contract().getUnitmeasure() != null &&
          service.getService2Contract().getUnitmeasure().getId().equals(defaults.unitmeasureService_id)) {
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
      if (LeverageDocument.needObsoleteDocument(docId, entityManager)) {
        Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE);
        Long toStepId = serviceLeverageDocument.getWorkflowStepId(docId, statusObsoleteId);
        if (toStepId == null) {
          StatusEntity status = entityManager.find(StatusEntity.class, statusObsoleteId);
          String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", status.getName());
          throw new ApplicationException(msg);
        }
        Locale locale = HttpRequestHelper.getCurrentLocale();
        appContext.publishEvent(new TransactionAfterCommitEvent(() -> {
          try {
            wfService.changeStep(StoringDocumentEntity.class, docId, toStepId, null, null, false, locale);
          } catch (Exception e) {
            usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
          }
        }));
      } else {
        StormCache.remove(StoringDocument.class, docId);
        StoringDocument doc = findByID(StoringDocument.class, docId);
        res = doc.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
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
*/
    if (ScmoTools.isEmptyId(documentId) || documentIds == null) {
      return;
    }
    StoringDocumentEntity baseDoc = entityManager.find(StoringDocumentEntity.class, documentId);
    if (baseDoc == null || baseDoc.getStatus() == null || !baseDoc.getStatus().getIsApproved()) {
      throw new ApplicationException(String.format("Статус %s выбранного документа %s не соответствует правилам консолидации.",
        baseDoc != null && baseDoc.getStatus() != null ? baseDoc.getStatus().getStormSingleString() : STR_EMPTY,
        baseDoc != null ? baseDoc.getCode() : STR_EMPTY));
    }
    Map<Long, StoringDocumentEntity> allDocsMap = entityManager
      .createQuery("select e from StoringDocumentEntity e where e.id in (:ids)", StoringDocumentEntity.class)
      .setParameter("ids", documentIds)
      .getResultStream().collect(Collectors.toMap(StoringDocumentEntity::getId, Function.identity()));
    List<StoringDocumentEntity> docs = allDocsMap.values().stream()
      .filter(doc -> !documentId.equals(doc.getId()))
      .filter(doc -> Objects.equals(doc.getStockNode(), baseDoc.getStockNode()))
      .collect(Collectors.toList());
    if (docs.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не выполнена, так как отличаются склады документов исполнения.");
      return;
    }
    docs = docs.stream()
      .filter(doc -> !documentId.equals(doc.getId()))
      .filter(doc -> doc.getStatus() != null && doc.getStatus().getIsApproved())
      .collect(Collectors.toList());
    if (docs.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не выполнена, так как выбраны Документы исполнения, которые выполнены или в работе.");
      return;
    }

    StormResult res;

    // Перенос строк в базовый документ
    List<Long> docIds = docs.stream().map(EntityBase::getId).distinct().collect(Collectors.toList());
    List<Long> unprocessedDocIds = new ArrayList<>(documentIds);
    unprocessedDocIds.removeAll(docIds);
    unprocessedDocIds.remove(documentId);
    // Определим требуемый статус плеча по существующим плечам базового документа
    // TODO использовать более надежный способ определения статуса плеч через шаг документа,
    //  либо менять статусы плеч через откат-накат шагов документа
    List<JobStepEntity> jsOldList = baseDoc.getLeverages().stream()
      .map(JobComponentLogisticEntity::getFirstJobstep).filter(Objects::nonNull)
      .collect(Collectors.toList());
    StatusEntity toStatus = jsOldList.stream().map(JobStepEntity::getStatus).filter(Objects::nonNull).findAny().orElse(null);
    LocalDateTime datePromisedEnd = jsOldList.stream().map(JobStepEntity::getDatePromisedEnd).filter(Objects::nonNull).findAny().orElse(null);
    for (StoringDocumentEntity doc : docs) {
      if (doc.getLines() != null) {
        for (LeverageDocumentLineEntity line : doc.getLines()) {
          line.setDocument(baseDoc);

          JobComponentLogisticEntity leverage = line.getJobComponentLogistic();
          if (leverage != null) {
            // Привести статус плеч в соответствие с шагом документа
            if (leverage.getFirstJobstep() != null) {
              JobStepEntity js = leverage.getFirstJobstep();
              if (toStatus != null) {
                js.setStatus(toStatus);
              }
              if (!Objects.equals(js.getDatePromisedEnd(), datePromisedEnd)) {
                js.setDatePromisedEnd(datePromisedEnd);
              }
            }
          }
        }
      }
    }

    // Перенос услуг
    moveDocServicesToDoc(documentId, docIds);

    // Удаление документов
    for (Long docId : docIds) {
      if (LeverageDocument.needObsoleteDocument(docId, entityManager)) {
        Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE);
        Long toStepId = serviceLeverageDocument.getWorkflowStepId(docId, statusObsoleteId);
        if (toStepId == null) {
          StatusEntity status = entityManager.find(StatusEntity.class, statusObsoleteId);
          String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", status.getName());
          throw new ApplicationException(msg);
        }
        Locale locale = HttpRequestHelper.getCurrentLocale();
        appContext.publishEvent(new TransactionAfterCommitEvent(() -> {
          try {
            wfService.changeStep(StoringDocumentEntity.class, docId, toStepId, null, null, false, locale);
          } catch (Exception e) {
            usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
          }
        }));
      } else {
        StormCache.remove(StoringDocument.class, docId);
        StoringDocument doc = findByID(StoringDocument.class, docId);
        res = doc.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }

    if (unprocessedDocIds.isEmpty()) {
      usr.createMessage(UserMessageLevel.INFO, "Консолидация прошла успешно");
      return;
    }
    String docCodes = docs.stream()
      .map(allDocsMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    String msg = String.format("Документы %s были консолидированы.", docCodes);
    usr.createMessage(UserMessageLevel.INFO, msg);
    docCodes = unprocessedDocIds.stream()
      .map(allDocsMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    msg = String.format("Документы %s не подпадают под правила консолидации.", docCodes);
    usr.createMessage(UserMessageLevel.WARN, msg);
  }

  /**
   * Перенос услуг из документов исполнения в другой документ
   *
   * @param documentId ID целевого документа исполнения, куда будут перенесены услуги
   * @param docIds     список ID документов исполнения для консолидации
   */
  protected void moveDocServicesToDoc(Long documentId, List<Long> docIds) {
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
        LeverageDocumentEntity doc = entityManager.find(LeverageDocumentEntity.class, documentId);
        service.setDocument(doc);
        LogisticDefaults defaults = LogisticDefaults.obtainRO();
        if (defaults != null && service.getService2Contract().getUnitmeasure() != null &&
          service.getService2Contract().getUnitmeasure().getId().equals(defaults.unitmeasureService_id)) {
          service.setQty(LeverageDocumentService.calcQty(documentId, entityManager));
        }
        existingServices.put(service.getService2Contract(), service);
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void createShipmentDocumentsFromTransportDoc(Long fromDocumentId, UserBase usr) {
    LeverageDocumentEntity fromDocument = null;
    if (ScmoTools.isNotEmptyId(fromDocumentId)) {
      fromDocument = entityManager.find(LeverageDocumentEntity.class, fromDocumentId);
    }
    if (fromDocument == null) {
      return;
    }
    // Правила консолидации:
    // У плеч должны совпадать контрагент-грузоотправитель, адрес отгрузки, контрагент-исполнитель.
    // Контракты, указанные в плечах должны совпадать, или плечи должны иметь одинаковое значение атрибута "Головной контракт",
    // или один из договоров в плечах является Головным контрактом к договорам в остальных плечах,
    // или у как минимум у одного плеча контракт с Исполнителем указан, а в остальных контракт не указан.
    // Плечи с пустыми атрибутами исполнитель/контракт консолидируются с плечом с заполненными атрибутами с самой ранней ПД начала.
    // Если консолидированы плечи с разными контрактами, в ДИ в таком случае прописывать "Головной контракт".
    List<Long> fromdocJcs = fromDocument.getLeverages().stream()
      .map(JobComponentLogisticEntity::getJobcomponent).filter(Objects::nonNull)
      .map(EntityBase::getId)
      .collect(Collectors.toList());
    if (fromdocJcs.isEmpty()) {
      return;
    }
    List<TransportationLogViewEntity> storingLeverages = entityManager
      .createQuery("select e from TransportationLogViewEntity e " +
        "join e.itemLogistic il " +
        "where e.parentJobComponent.id in (:jcIds) " +
        "  and e.jobComponentLogistic.extensionType = :jclType " +
        "  and il.serviceType.leverageType = :sType " +
        "  and e.logisticsorder is not null", TransportationLogViewEntity.class)
      .setParameter("jcIds", fromdocJcs)
      .setParameter("jclType", LEVERAGE)
      .setParameter("sType", STORING)
      .getResultList();
    if (storingLeverages.isEmpty()) {
      return;
    }
    if (fromDocument.getTransportationType() == null || !TRUE.equals(fromDocument.getTransportationType().getSelfdelivery())) {
      storingLeverages.stream()
        .filter(l -> l.getPrevJobComponentLogistic() != null) //только если Хранение не первое плечо
        .filter(l
          -> l.getDocuments() == null || l.getDocuments().isEmpty()
          || l.getDocuments().stream().noneMatch(d -> LeverageDocument.DOCUMENT_TYPE.ST.equals(d.getDocumentType())))
        .findAny().ifPresent(l -> {
          throw new ApplicationException("На предыдущем плече Хранения должно существовать ДИ поступления.");
        });
    }

    Map<StDocAggregator, List<TransportationLogViewEntity>> aggMap = storingLeverages.stream().collect(Collectors.groupingBy(StDocAggregator::new));

    Long workflowId = wfService.getDefaultWorkflow(ShipmentDocument.class);
    Long docInitStatusId = null;
    Long workflowStepId = null;
    if (workflowId != null) {
      workflowStepId = wfService.getFirstStep(workflowId);
      docInitStatusId = Optional.ofNullable(entityManager.find(WorkflowStepEntity.class, workflowStepId))
        .map(WorkflowStepEntity::getChangeStatusTo).filter(Objects::nonNull)
        .map(EntityBase::getId).orElse(null);
    }
    if (docInitStatusId == null) {
      //TODO вернуть после настройки матрицы статусов    Long docInitStatusId = stService.getInitStatusId(StatusAllowedShipmentDocument.class, usr);
      docInitStatusId = StormCache.findIDByStr(Status.class, Status.PROCESSING);
      if (docInitStatusId == null) {
        throw new ApplicationException("Для документов исполнения отгрузки с СВХ не настроена матрица допустимых переходов статусов.");
      }
    }

    for (StDocAggregator aggregator : aggMap.keySet()) {
      Map<StDocSubAggregator, List<TransportationLogViewEntity>> aggSubMap = aggMap.get(aggregator).stream()
        .collect(Collectors.groupingBy(StDocSubAggregator::new));
      List<StDocSubAggregator> subAggs = aggSubMap.keySet().stream()
        .sorted(Comparator
          .comparing(agg -> ((StDocSubAggregator) agg).getContractor_id() == null) //сначала не NULL
          .thenComparing(agg -> ((StDocSubAggregator) agg).getContract_id() == null) //сначала не NULL
          .thenComparing(agg -> aggSubMap.get(agg).stream()
              .map(TransportationLogViewEntity::getDateStart).filter(Objects::nonNull).min(LocalDateTime::compareTo).orElse(null),
            Comparator.nullsLast(Comparator.naturalOrder()))
        )
        .collect(Collectors.toList());
      for (StDocSubAggregator subAggregator : subAggs) {
        List<TransportationLogViewEntity> leverageList = aggSubMap.get(subAggregator);
        if (leverageList.isEmpty()) { //из этого ДИ уже забрали все плечи с пустым атрибутом контракт
          continue;
        }
        // Заберем в этот ДИ плечи с пустым атрибутом контракт
        if (subAggregator.getContract_id() != null) {
          subAggs.stream()
            .filter(agg -> agg.getContract_id() == null)
            .forEach(agg -> {
//              List<TransportationLogViewEntity> lst = aggSubMap.get(agg);
//              leverageList.addAll(lst);
//              lst.clear();
              leverageList.addAll(aggSubMap.get(agg));
              aggSubMap.put(agg, new ArrayList<>());
            });
        }

//        long cntContracts = leverageList.stream()
//          .map(l -> getEntityId(l.getJobComponentLogistic().getContract())).filter(Objects::nonNull).distinct().count();
        TransportationLogViewEntity leverage0 = leverageList.get(0);

        ShipmentDocument doc = new ShipmentDocument();
        doc.shipper_id = subAggregator.getShipper_id();
        doc.shipperAddress_id = subAggregator.getShipperAddress_id();
        doc.shipperContact_id = getEntityId(leverage0.getJobComponentLogistic().getShipperContact());
        doc.receiver_id = getEntityId(leverage0.getItemLogistic().getReceiver());
        doc.receiverAddress_id = getEntityId(leverage0.getItemLogistic().getReceiverAddress());
        doc.receiverContact_id = getEntityId(leverage0.getJobComponentLogistic().getReceiverContact());
        doc.stockNode_id = subAggregator.getStockNode_id();
        doc.contractor_id = subAggregator.getContractor_id();
//        doc.contract_id = cntContracts == 1 ? getEntityId(leverage0.getJobComponentLogistic().getContract()) : subAggregator.getContract_id();
        doc.contract_id = subAggregator.getContract_id();
        doc.contractorContact_id = getEntityId(leverage0.getJobComponentLogistic().getContractorContact());
//        doc.driverFullName = fromDocument.getDriverFullName();
        doc.driverContact_id = getEntityId(fromDocument.getDriverContact());
        doc.driverPhone = fromDocument.getDriverPhone();
        doc.driverPhones_ids = fromDocument.getDriverPhones() != null
          ? fromDocument.getDriverPhones().parallelStream()
          .map(EntityBase::getId).map(Object::toString)
          .sorted().collect(Collectors.joining(LINKED_DELIM))
          : STR_EMPTY;
        doc.driverPassportNumber = fromDocument.getDriverPassportNumber();
        doc.driverPassportSeries = fromDocument.getDriverPassportSeries();
        doc.driverPassportData = fromDocument.getDriverPassportData();
//        doc.vehicleNo = fromDocument.getVehicleNo();
        doc.transportfleet_id = getEntityId(fromDocument.getTransportfleet());
        doc.status_id = docInitStatusId;
        doc.parentDocument_id = fromDocumentId;
//        doc.waybill = fromDocument.getStormSingleString();
//        doc.contractorOrderNumber = fromDocument.getStormSingleString();
        if (workflowId != null) {
          doc.workflowStep_workflow_id = workflowId;
          doc.workflowStep_id = workflowStepId;
        }
        fillShipmentDocumentExtData(doc);
        StormResult res = doc.save(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }

        ShipmentDocumentEntity document = entityManager.getReference(ShipmentDocumentEntity.class, doc.id);

        for (TransportationLogViewEntity leverage : leverageList) {
          JobComponentLogisticEntity jcl = leverage.getJobComponentLogistic();
          // Добавить строку документа
          LeverageDocumentLineEntity line = new LeverageDocumentLineEntity();
          line.setDocument(document);
          line.setJobComponentLogistic(jcl);
          entityManager.persist(line);

          if (jcl.getContract() == null && subAggregator.contract_id != null) {
            ContractEntity contract = entityManager.find(ContractEntity.class, subAggregator.contract_id);
            jcl.setContract(contract);
          }
//TODO уточнить необходимость          logisticsOrderService.changeWorkflowStepByLeveragesStatus(getEntityId(leverage.getLogisticsorder())); // Изменить шаг РП заявки
        }
        // Заполнение тарных мест из заявок
        List<Long> loIds = leverageList.stream()
          .map(l -> getEntityId(l.getLogisticsorder())).filter(Objects::nonNull)
          .distinct().collect(Collectors.toList());
        List<LogisticsOrderPackages> pckList = asList(LogisticsOrderPackages.class, null, "",
          new Search().in("!logisticsorder_id", loIds));
        for (LogisticsOrderPackages loPck : pckList) {
          LeverageDocumentPackage docPck = copyEntity(loPck, new LeverageDocumentPackage(), mef -> true);
          docPck.document_id = doc.id;
          docPck.logisticsorderPackage_id = loPck.id;
          docPck.totalServicesAmountBasicCurrency = null;
          docPck.totalServicesAmount = null;
          docPck.number = null;
          /**
           * #16949
           * При создании ДИ хранения на отгрузку (ShipmentDocument) для тарных мест заполнить Идентификатор тарного места (container_identifier) 
           * значением для этого же тарного места в объекте ДИ хранения на поставку (StoringDocument).
           * Беру данные из последнего документа StoringDocument по тарному месту
           * */
          List<LeverageDocumentPackageEntity> listLeverageDocumentPackageEntity = entityManager
            .createQuery(""
                + "select"
                + " e"
                + " from LeverageDocumentPackageEntity e"
                + " where e.logisticsorderPackage.id = :pLdpId"
                + " and e.document.documentType = :pDocumentType"
                + " order by e.document.createDate desc"
              , LeverageDocumentPackageEntity.class)
            .setParameter("pLdpId", loPck.id)
            .setParameter("pDocumentType", LeverageDocument.DOCUMENT_TYPE.ST)
            .setMaxResults(1)
            .getResultList();
          if (!listLeverageDocumentPackageEntity.isEmpty()) {
            docPck.containerIdentifier = listLeverageDocumentPackageEntity.get(0).getContainerIdentifier();
          }
          docPck.postRecalc = true;
          res = docPck.save(usr, false, false, null);
          if (!res.wasSuccessful()) {
            throw new ApplicationException(res.getLastMessage());
          }
        }
        serviceLeverageDocument.allocateServicesAmountByPackage(doc.bundle_id, doc.id, usr);
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void consolidateChildShipmentDocuments(Long parentDocumentId, List<Long> parentDocIds, UserBase usr) {
    if (ScmoTools.isEmptyId(parentDocumentId) || parentDocIds == null || parentDocIds.isEmpty()) {
      return;
    }
    TransportationDocumentEntity document = entityManager.find(TransportationDocumentEntity.class, parentDocumentId);
    if (document == null) {
      return;
    }
    List<Long> allParentDocIds = new ArrayList<>(parentDocIds);
    allParentDocIds.add(parentDocumentId);
    List<ShipmentDocumentEntity> allDocs = entityManager
      .createQuery("select e from ShipmentDocumentEntity e where e.parentDocument.id in (:ids)", ShipmentDocumentEntity.class)
      .setParameter("ids", allParentDocIds)
      .getResultList();
    if (allDocs.isEmpty()) {
      return;
    }
    Map<StDocSubAggregator, List<ShipmentDocumentEntity>> allDocsMap = allDocs.stream().collect(Collectors.groupingBy(StDocSubAggregator::new));
    for (StDocSubAggregator subAggregator : allDocsMap.keySet()) {
      List<ShipmentDocumentEntity> docs = allDocsMap.get(subAggregator);
      List<Long> childDocsIds = docs.stream().map(EntityBase::getId).collect(Collectors.toList());
      Long baseChildDocId = docs.stream()
        .filter(doc -> parentDocumentId.equals(doc.getParentDocument().getId()))
        .map(EntityBase::getId)
        .findAny().orElse(null);
      if (baseChildDocId != null) {
        if (docs.size() == 1) {
          continue; //под данные правила консолидации попадает только базовый дочерний ДИ, значит консолидировать нечего
        }
        // Если в родительском ДИ есть подходящий дочерний, то консолидируем другие дочерние в него
        self.consolidateStoringDocuments(baseChildDocId, childDocsIds, usr);
      } else {
        // Если в родительском ДИ нет подходящего дочернего, то берем первый попавшийся и консолидируем в него
        ShipmentDocumentEntity baseChildDoc = docs.get(0);
        baseChildDocId = baseChildDoc.getId();
        baseChildDoc.setParentDocument(document);
        self.consolidateStoringDocuments(baseChildDocId, childDocsIds, usr);
      }
    }
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void consolidateShipmentDocuments(Long documentId, List<Long> documentIds, UserBase usr) {
    if (ScmoTools.isEmptyId(documentId) || documentIds == null) {
      return;
    }
    ShipmentDocumentEntity baseDoc = entityManager.find(ShipmentDocumentEntity.class, documentId);
    if (baseDoc == null || baseDoc.getStatus() == null || (!baseDoc.getStatus().getIsApproved() && !baseDoc.getStatus().getIsProcessing())) {
      throw new ApplicationException(String.format("Статус %s выбранного документа %s не соответствует правилам консолидации.",
        baseDoc != null && baseDoc.getStatus() != null ? baseDoc.getStatus().getStormSingleString() : STR_EMPTY,
        baseDoc != null ? baseDoc.getCode() : STR_EMPTY));
    }
    Map<Long, ShipmentDocumentEntity> allDocsMap = entityManager
      .createQuery("select e from ShipmentDocumentEntity e where e.id in (:ids)", ShipmentDocumentEntity.class)
      .setParameter("ids", documentIds)
      .getResultStream().collect(Collectors.toMap(ShipmentDocumentEntity::getId, Function.identity()));
    List<ShipmentDocumentEntity> docs = allDocsMap.values().stream()
      .filter(doc -> !documentId.equals(doc.getId()))
      .filter(doc -> Objects.equals(doc.getStockNode(), baseDoc.getStockNode()))
      .collect(Collectors.toList());
    if (docs.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не выполнена, так как отличаются склады отгрузки документов исполнения.");
      return;
    }
    docs = docs.stream()
      .filter(doc -> !documentId.equals(doc.getId()))
      .filter(doc -> doc.getStatus() != null && (doc.getStatus().getIsApproved() || doc.getStatus().getIsProcessing()))
      .collect(Collectors.toList());
    if (docs.isEmpty()) {
      usr.createMessage(UserMessageLevel.WARN,
        "Консолидация не выполнена, так как выбраны выполненные Документы исполнения.");
      return;
    }

    StormResult res;

    // Перенос строк в базовый документ
    List<Long> docIds = docs.stream().map(EntityBase::getId).distinct().collect(Collectors.toList());
    List<Long> unprocessedDocIds = new ArrayList<>(documentIds);
    unprocessedDocIds.removeAll(docIds);
    unprocessedDocIds.remove(documentId);
    // Определим требуемый статус плеча по существующим плечам базового документа
    // TODO использовать более надежный способ определения статуса плеч через шаг документа,
    //  либо менять статусы плеч через откат-накат шагов документа
    List<JobStepEntity> jsOldList = baseDoc.getLeverages().stream()
      .map(JobComponentLogisticEntity::getFirstJobstep).filter(Objects::nonNull)
      .collect(Collectors.toList());
    StatusEntity toStatus = jsOldList.stream().map(JobStepEntity::getStatus).filter(Objects::nonNull).findAny().orElse(null);
    LocalDateTime datePromisedEnd = jsOldList.stream().map(JobStepEntity::getDatePromisedEnd).filter(Objects::nonNull).findAny().orElse(null);
    for (ShipmentDocumentEntity doc : docs) {
      if (doc.getLines() != null) {
        for (LeverageDocumentLineEntity line : doc.getLines()) {
          line.setDocument(baseDoc);

          JobComponentLogisticEntity leverage = line.getJobComponentLogistic();
          if (leverage != null) {
            // Привести статус плеч в соответствие с шагом документа
            if (leverage.getFirstJobstep() != null) {
              JobStepEntity js = leverage.getFirstJobstep();
              if (toStatus != null) {
                js.setStatus(toStatus);
              }
              if (!Objects.equals(js.getDatePromisedEnd(), datePromisedEnd)) {
                js.setDatePromisedEnd(datePromisedEnd);
              }
            }
          }
        }
      }
    }

    // Перенос услуг
    moveDocServicesToDoc(documentId, docIds);

    // Удаление документов
    for (Long docId : docIds) {
      if (LeverageDocument.needObsoleteDocument(docId, entityManager)) {
        Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE);
        Long toStepId = serviceLeverageDocument.getWorkflowStepId(docId, statusObsoleteId);
        if (toStepId == null) {
          StatusEntity status = entityManager.find(StatusEntity.class, statusObsoleteId);
          String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", status.getName());
          throw new ApplicationException(msg);
        }
        Locale locale = HttpRequestHelper.getCurrentLocale();
        appContext.publishEvent(new TransactionAfterCommitEvent(() -> {
          try {
            wfService.changeStep(ShipmentDocumentEntity.class, docId, toStepId, null, null, false, locale);
          } catch (Exception e) {
            usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
          }
        }));
      } else {
        StormCache.remove(ShipmentDocument.class, docId);
        ShipmentDocument doc = findByID(ShipmentDocument.class, docId);
        res = doc.delete(usr, true, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }

    if (unprocessedDocIds.isEmpty()) {
      usr.createMessage(UserMessageLevel.INFO, "Консолидация прошла успешно");
      return;
    }
    String docCodes = docs.stream()
      .map(allDocsMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    String msg = String.format("Документы %s были консолидированы.", docCodes);
    usr.createMessage(UserMessageLevel.INFO, msg);
    docCodes = unprocessedDocIds.stream()
      .map(allDocsMap::get).filter(Objects::nonNull)
      .map(LeverageDocumentEntity::getCode).filter(StringUtils::isNotBlank)
      .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
    msg = String.format("Документы %s не подпадают под правила консолидации.", docCodes);
    usr.createMessage(UserMessageLevel.WARN, msg);
  }

  /**
   * Точка расширения для дополнительной логики заполнения модели документа исполнения отгрузки с СВХ
   *
   * @param doc модель ДИ для заполнения
   */
  protected void fillShipmentDocumentExtData(ShipmentDocument doc) {
  }

  /** {@inheritDoc} */
  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void deleteShipmentDocumentsFromTransportDoc(Long fromDocumentId, UserBase usr) {
    if (ScmoTools.isEmptyId(fromDocumentId)) {
      return;
    }
    Set<ShipmentDocument> docs = entityManager
      .createQuery("select e from LeverageDocumentEntity e " +
        "where e.documentType = :docType " +
        "  and e.parentDocument.id = :docId", LeverageDocumentEntity.class)
      .setParameter("docType", LeverageDocument.DOCUMENT_TYPE.SH)
      .setParameter("docId", fromDocumentId)
      .getResultStream()
      .map(doc -> dataSource.entity2Model(doc, ShipmentDocument.class, null, null, entityManager)).filter(Objects::nonNull)
      .collect(Collectors.toSet());
    if (docs.isEmpty()) {
      return;
    }
    List<ShipmentDocument> wrongStepDocs = docs.stream()
      .filter(doc -> {
        Long wfFirstStepId = wfService.getFirstStep(doc.getWorkflow_id());
        return !Objects.equals(wfFirstStepId, doc.workflowStep_id);
      })
      .collect(Collectors.toList());
    if (!wrongStepDocs.isEmpty()) {
      String docCodes = wrongStepDocs.stream()
        .map(doc -> doc.str_code).filter(StringUtils::isNotBlank)
        .distinct().sorted().collect(Collectors.joining(STR_COMMA_SPACE));
      throw new ApplicationException(String.format(
        "Необходимо перевести связанные Документы Исполнения Хранения %s на первый шаг Рабочего процесса.", docCodes));
    }
    for (ShipmentDocument doc : docs) {
      if (LeverageDocument.needObsoleteDocument(doc.id, entityManager)) {
        Long statusObsoleteId = StormCache.findIDByStr(Status.class, Status.OBSOLETE);
        Long toStepId = serviceLeverageDocument.getWorkflowStepId(doc.id, statusObsoleteId);
        if (toStepId == null) {
          StatusEntity status = entityManager.find(StatusEntity.class, statusObsoleteId);
          String msg = String.format("Не удалось определить шаг с изменением статуса на \"%s\".", status.getName());
          throw new ApplicationException(msg);
        }
        Locale locale = HttpRequestHelper.getCurrentLocale();
        appContext.publishEvent(new TransactionAfterCommitEvent(() -> {
          try {
            wfService.changeStep(ShipmentDocumentEntity.class, doc.id, toStepId, null, null, false, locale);
          } catch (Exception e) {
            usr.createMessage(UserMessageLevel.ERROR, e.getLocalizedMessage());
          }
        }));
      } else {
        StormResult res = doc.delete(usr, false, false, null);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }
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
    Long jsNewStatusId = stService.getInitStatusId(StatusAllowed.ENTITY_NAME_JOBSTEPLOG, usr);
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
        jobStep.setMlmNode(lo.getMlmNode() != null ? lo.getMlmNode() : routeRevisionServiceLogistic.getLogisticSite());
        jobStep.setStepPlaningParms(MlmNode.STEPPLANNINGPARMS.BYSTEP.name());
        jobStep.setControlIssue(Site.CONTROL_ISSUE.NOT);
        jobStep.setProductionTime(BigDecimal.ZERO);
//        jobStep.setIsProductionTimeFixed(false);
        jobStep.setFixedProductionTime(BigDecimal.ZERO);
        jobStep.setDateArrival(parentJc.getDateDue());
        jobStep.setDatePromisedEnd(leverage.js_date_promised_end);
        jobStep.setDateActualStart(leverage.js_date_actual_start);
        jobStep.setDateActualEnd(leverage.js_date_actual_end);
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
//    js.setIsProductionTimeFixed(false);
    js.setFixedProductionTime(BigDecimal.ZERO);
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
      mlmNode = routeRevisionServiceLogistic.getLogisticSite();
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
      exclJobCompId = EMPTY_ID;
    }
    List<JobComponentEntity> jcs = entityManager
      .createQuery("select jc from JobComponentLogisticEntity e " +
        "join e.jobcomponent jc " +
        "where jc.jobstep.id = :jsId and jc.id <> :exclJcId " +
        "  and e.extensionType = :extType", JobComponentEntity.class)
      .setParameter("jsId", oldJobStepId)
      .setParameter("exclJcId", exclJobCompId)
      .setParameter("extType", LEVERAGE)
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
    List<MetaEntityField> rrevCols = getEntityBaseColumns(RouteRevisionLog.class).stream()
      .filter(mef -> RouteRevisionLogistic.class.getName().equals(mef.extensionClass))
      .collect(Collectors.toList());
    for (MetaEntityField mefRrev : rrevCols) {
      MetaEntityField mefLeverage = MetaEntityField.getFieldMeta(JobLeverage.class, mefRrev.field_name);
      if (mefLeverage != null) {
        mefRrev.fld(routeRevision, mefLeverage.fld(leverage));
      }
    }
    routeRevision.externalCols.put("viewLeverage_shipper_id", leverage.shipper_id);
    routeRevision.externalCols.put("viewLeverage_shipperAddress_id", leverage.shipperAddress_id);
    routeRevision.externalCols.put("viewLeverage_receiver_id", leverage.receiver_id);
    routeRevision.externalCols.put("viewLeverage_receiverAddress_id", leverage.receiverAddress_id);
    routeRevision.externalCols.put("viewLeverage_shippingArea_id", leverage.shippingArea_id);
    routeRevision.externalCols.put("viewLeverage_deliveryArea_id", leverage.deliveryArea_id);
    routeRevision.externalCols.put("viewLeverage_serviceType_id", leverage.serviceType_id);
  }

  /**
   * Копирование значений атрибутов из JobLeverage в ItemLogistic по совпадению наименования атрибута
   */
  private void setItemExternalCols(JobLeverage leverage, ItemLog item) {
    List<MetaEntityField> itemCols = getEntityBaseColumns(ItemLog.class).stream()
      .filter(mef -> ItemLogistic.class.getName().equals(mef.extensionClass))
      .collect(Collectors.toList());
    for (MetaEntityField mefItem : itemCols) {
      MetaEntityField mefLeverage = MetaEntityField.getFieldMeta(JobLeverage.class, mefItem.field_name);
      if (mefLeverage != null) {
        mefItem.fld(item, mefLeverage.fld(leverage));
      }
    }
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
    ServiceType.LEVERAGE_TYPE type = valueOf(leverageType);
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

    if (leverageType.equals(TRANSPORT)) {
      pubClass = TransportationLog.class;
    } else if (leverageType.equals(MULTIPURPOSE)) {
      pubClass = MultipurposeHaulLog.class;
    } else if (leverageType.equals(STORING)) {
      pubClass = StoringLog.class;
    } //TODO прочие типы плечей надо тоже добавить, когда будут для них экраны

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

  @Override
  public String checkVolumeAndGrossWeightExceed(TransportationTypeEntity transportationType, BigDecimal packsVolume, BigDecimal packsGrossWeight) {
    if (transportationType == null || transportationType.getVolume() == null || transportationType.getGrossWeight() == null) {
      return String.format("Не определены показатели Объем (м3)/Вес (кг) для Вида транспорта %s", transportationType != null ? transportationType.getStormSingleString() : "");
    }
    BigDecimal transportVolume = transportationType.getVolume();
    BigDecimal transportGrossWeight = transportationType.getGrossWeight();
    DecimalFormat decimalFormatter = new DecimalFormat("###,##0.00");
    boolean isVolumeExceed = packsVolume.compareTo(transportVolume) >= 0;
    boolean isGrossWeightExceed = packsGrossWeight.compareTo(transportGrossWeight) >= 0;
    if (isVolumeExceed || isGrossWeightExceed) {
      return String.format("Суммарные показатели (Объем = %s м³, вес = %s кг) тарных мест превышают установленные показатели для " +
                      "Вида транспорта %s (Объем = %s м³, вес = %s кг).", decimalFormatter.format(packsVolume), decimalFormatter.format(packsGrossWeight),
              transportationType.getStormSingleString(), decimalFormatter.format(transportVolume), decimalFormatter.format(transportGrossWeight));
    }
    return "";
  }


  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  @Override
  public void messageToForeman(Long leverageId, Long oldForemanId, Long newForemanId, UserBase usr) {
    if (ScmoTools.isEmptyId(leverageId) || Objects.equals(oldForemanId, newForemanId)) {
      return;
    }
    MetaEntity me = MetaEntity.getForEntityClass(LogisticsOrder.class);
    if (me == null) {
      return;
    }

    TransportationLogViewEntity leverage = entityManager.find(TransportationLogViewEntity.class, leverageId);
    if (leverage == null || leverage.getLogisticsorder() == null) {
      return;
    }
    boolean isOk = Optional
      .ofNullable(leverage.getFirstJobstep())
      .map(JobStepEntity::getStatus)
      .filter(s
        -> s.compareToMaxInternalFlag(Status.InternalFlags.IS_COMPLETED) < 0
        && s.compareToMinInternalFlag(Status.InternalFlags.IS_STOPPED) > 0)
      .isPresent();
    if (!isOk) {
      return;
    }
    Employee oldForeman = StormEntity.findByIDRO(Employee.class, oldForemanId);
    Employee newForeman = StormEntity.findByIDRO(Employee.class, newForemanId);
    if (oldForeman == null && newForeman == null) {
      return;
    }

    List<Long> grpIdList = new ArrayList<>();
    if (oldForeman != null) {
      Long recipientId = employeeService.getUserByEmployee(oldForemanId);
      if (recipientId != null) {
        grpIdList.add(recipientId);
      }
    }
    if (newForeman != null) {
      Long recipientId = employeeService.getUserByEmployee(newForemanId);
      if (recipientId != null) {
        grpIdList.add(recipientId);
      }
    }
    if (grpIdList.isEmpty()) {
      return;
    }

    String locode = leverage.getLogisticsorder().getCode();
    String subject = String.format("Изменился ответственный за плечо заявки %s", locode);
    String body;
    if (oldForeman != null && newForeman != null) {
      body = String.format("Ответственный за плечо заявки %s изменился с %s на %s", locode, oldForeman.presentAsSingleString(), newForeman.presentAsSingleString());
    } else if (newForeman != null) {
      body = String.format("Ответственным за плечо заявки %s назначен %s", locode, newForeman.presentAsSingleString());
    } else {
      body = String.format("%s удален из ответственных за плечо заявки %s", oldForeman.presentAsSingleString(), locode);
    }

    ObjectMessage msg = new ObjectMessage();
    msg.objectId = leverage.getLogisticsorder().getId();
    msg.me_id = me.id;
    msg.messageType = ObjectMessageType.NOTIFICATION.name();
    msg.subject = subject;
    msg.body = body;
    StormResult res = msg.save(usr, false, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }

    objectMessageService.saveRecipients(grpIdList, msg.id, usr.id);
  }


  private static <T extends EntityBase> Long getEntityId(T entity) {
    return entity != null ? entity.getId() : null;
  }

  protected <T> HashSet<T> toHashSet(Set<T> set) {
    return set != null ? new HashSet<>(set) : new HashSet<>();
  }

  private BigDecimal getTotalAmountBasicCurrency(Long document_id) {
    return document_id == null ? null : LeverageDocumentService.asStream(LeverageDocumentService.class, null, null, new Search().eqUnquoted("document_id", document_id)).map(l -> l.total_amount_basic_currency).filter(c -> c != null).reduce(BigDecimal::add).orElse(ZERO);
  }
}
