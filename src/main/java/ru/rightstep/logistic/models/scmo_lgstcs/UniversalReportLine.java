package ru.rightstep.logistic.models.scmo_lgstcs;

import org.springframework.http.ResponseEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.UniversalReportLineEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_mlm.WarehouseLog;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_bpm.WorkflowStep;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mlm.MlmNode;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;

import javax.annotation.Nullable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType.LOGISTICS_ORDER_TYPE_BACK_FILTER_JS;

@StormLang(ru = "Строка универсального отчета", en = "Universal Report line")
@StormEntityConfig(disableCreate = true, disableEdit = true, disableCopy = true, disableBulkUpdate = true, disableSave = true,
        defaultOrder = {@StormDefaultOrder(column = "logisticsorderCode"), @StormDefaultOrder(column = "number")})
public class UniversalReportLine extends StormEntityJPA<UniversalReportLineEntity> implements IOverrideMetaEntityRefs {

  public enum OBJECT_TYPE {
    @StormLang(en = "Order", ru = "Заявка")
    OR,
    @StormLang(en = "Transportation document", ru = "Документ транспорта")
    TR,
    @StormLang(en = "Storing document", ru = "Документ Хранения приемка")
    ST,
    @StormLang(en = "Shipment document", ru = "Документ Хранения отгрузка")
    SH,
    @StormLang(en = "Multipurpose haul document", ru = "Документ исполнения универсального плеча")
    MH;

    public static class CONST {
      public static final String OR = "OR";
      public static final String TR = "TR";
      public static final String ST = "ST";
      public static final String SH = "SH";
      public static final String MH = "MH";
    }
  }

  @StormColumn(orderNum = 10, useOnEdit = false)
  @StormLang(ru = "Тип объекта", en = "Object type")
  @StormFixedSelect(enumClass = OBJECT_TYPE.class)
  public String loObjectType;

  @StormColumn(orderNum = 20, useOnEdit = false)
  @StormLang(ru = "№ п/п", en = "Number")
  public Integer number;

  @StormColumn(orderNum = 30, useOnEdit = false)
  @StormLang(ru = "№ Заявки", en = "#")
  @StormEntityRef(lazyLinkTo = LogisticsOrder.class)
  public Long logisticsorder_id;

  @StormColumn(orderNum = 31, useOnTable = false, useOnEdit = false)
  @StormJPA("logisticsorder_code")
  public String logisticsorderCode;

  @StormColumn(orderNum = 40, useOnEdit = false)
  @StormLang(ru = "Дата заявки", en = "Receive date")
  public LocalDateTime dateReceive;

  @StormColumn(orderNum = 50, useOnEdit = false)
  @StormLang(ru = "Вид заявки", en = "Order type")
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class, forceShortPack = true,
          backFilterJS = LOGISTICS_ORDER_TYPE_BACK_FILTER_JS)
  public Long logisticsorderType_id;

  @StormColumn(orderNum = 60, useOnEdit = false)
  @StormLang(ru = "Маршрут", en = "Order route")
  public String orderRoute;

  @StormColumn(orderNum = 70, useOnEdit = false)
  @StormLang(ru = "Страхование", en = "Insurance")
  @StormEntityRef(lazyLinkTo = Insurance.class, forceShortPack = true)
  public Long insurance_id;

  @StormColumn(orderNum = 80, useOnEdit = false)
  @StormLang(ru = "Выполнено, %", en = "Completed, %")
  public BigDecimal completionRate;

  @StormColumn(orderNum = 90, useOnEdit = false)
  @StormLang(ru = "Дата готовности груза", en = "Ready to ship date")
  @StormJPA("dateReadyToShip")
  public LocalDateTime dateReadyToShip;

  @StormColumn(orderNum = 100, useOnEdit = false)
  @StormLang(ru = "Требуемая дата доставки", en = "Requested date")
  @StormJPA("requestedDate")
  public LocalDateTime requestedDate;

  @StormColumn(orderNum = 110, useOnEdit = false)
  @StormLang(ru = "Дата начала согласования плеча", en = "Approval start date")
  public LocalDateTime dateApprovalStart;

  @StormColumn(orderNum = 120, useOnEdit = false)
  @StormLang(ru = "Дата начала исполнения (план)", en = "Start date") // дата отгрузки план из заявки
  public LocalDateTime dateStart;

  @StormColumn(orderNum = 130, useOnEdit = false)
  @StormLang(ru = "Дата начала исполнения (ожидаемая)", en = "Calc start date") // дата отгрузки ожидаемая из заявки мануал на як
  public LocalDateTime dateCalcStart;

  @StormColumn(orderNum = 140, useOnEdit = false)
  @StormLang(ru = "Дата начала исполнения (факт)", en = "Actual end date") // дата отгрузки факт из заявки
  public LocalDateTime dateActualStart;

  @StormColumn(orderNum = 145, useOnEdit = false, useOnTable = false)
  @StormLang(ru = "Дата начала исполнения (факт) фильтр с заявкой", en = "Actual end date")
  public LocalDateTime dateActualStartLO;

  @StormColumn(orderNum = 146, useOnEdit = false, useOnTable = false)
  @StormLang(ru = "Дата начала исполнения (факт) фильтр без заявки", en = "Actual end date")
  public LocalDateTime dateActualStartNotLO;

  @StormColumn(orderNum = 150, useOnEdit = false)
  @StormLang(ru = "Дата завершения исполнения (план)", en = "Due date") // дата доставки план из заявки
  public LocalDateTime dateDue;

  @StormColumn(orderNum = 160, useOnEdit = false)
  @StormLang(ru = "Дата завершения исполнения (ожидаемая)", en = "Actual end date") // дата доставки ожидаемая из заявки мануал на як
  public LocalDateTime dateActualEndMan;

  @StormColumn(orderNum = 170, useOnEdit = false)
  @StormLang(ru = "Дата завершения исполнения (факт)", en = "Actual start date") // дата доставки факт из заявки
  public LocalDateTime  dateActualEnd;

  @StormColumn(orderNum = 175, useOnEdit = false, useOnTable = false)
  @StormLang(ru = "Дата завершения исполнения (факт) фильтр с заявкой", en = "Actual start date") // дата доставки факт из заявки
  public LocalDateTime  dateActualEndLO;

  @StormColumn(orderNum = 176, useOnEdit = false, useOnTable = false)
  @StormLang(ru = "Дата завершения исполнения (факт) фильтр без заявки", en = "Actual start date")
  public LocalDateTime  dateActualEndNotLO;

  @StormColumn(orderNum = 180, useOnEdit = false)
  @StormLang(ru = "Срок исполнения, дней план", en = "Execution time, days")
  public Integer executionTime;

  @StormColumn(orderNum = 190, useOnEdit = false)
  @StormLang(ru = "Срок исполнения, дней факт", en = "Execution time fact, days")
  public Integer executionTimeFact;

  @StormColumn(orderNum = 200, useOnEdit = false)
  @StormLang(ru = "Статус Заявки", en = "Status order")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  public Long orderStep_id;

  @StormColumn(orderNum = 210, useOnEdit = false)
  @StormLang(ru = "Статус плеча", en = "Leverage order")
  @StormEntityRef(lazyLinkTo = WorkflowStep.class)
  public Long leverageStep_id;

  @StormColumn(orderNum = 220, useOnEdit = false)
  @StormLang(ru = "Статус документа исполнения", en = "Document order")
  @StormEntityRef(lazyLinkTo = Status.class)
  public Long docStatus_id;

  @StormColumn(orderNum = 230, useOnEdit = false)
  @StormLang(ru = "Транспортировка РФ", en = "Shipment RF")
  public Boolean shipmentRF;

  @StormColumn(orderNum = 240, useOnEdit = false)
  @StormLang(ru = "Транспортировка международная", en = "Shipment abroad")
  public Boolean shipmentAbroad;

  @StormColumn(orderNum = 250)
  @StormLang(ru = "Таможенное оформление", en = "Customs")
  public Boolean customs;

  @StormColumn(orderNum = 260, useOnEdit = false)
  @StormLang(ru = "Заявка скорректирована", en = "Is changed")
  public Boolean isChanged;

  @StormColumn(orderNum = 270, useOnEdit = false)
  @StormLang(ru = "Доставка силами поставщика", en = "Delivery by supplier")
  public Boolean deliveryBySupplier;

  @StormColumn(orderNum = 280, useOnEdit = false)
  @StormLang(ru = "Отгрузка со склада силами поставщика", en = "Shipment by supplier")
  public Boolean shipmentBySupplier;

  @StormColumn(orderNum = 290, useOnEdit = false)
  @StormLang(ru = "Хранение", en = "Storing")
  public Boolean storing;

  @StormColumn(orderNum = 300, useOnEdit = false)
  @StormLang(ru = "Поставщик", en = "Supplier")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long supplier_id;

  @StormColumn(orderNum = 310, useOnEdit = false)
  @StormLang(ru = "Договор поставщика", en = "Supplier contract")
  @StormEntityRef(lazyLinkTo = Contract.class)
  public Long supplierContract_id;

  @StormColumn(orderNum = 320, useOnEdit = false)
  @StormLang(ru = "Условия поставки", en = "Delivery terms")
  @StormEntityRef(lazyLinkTo = Incoterm.class)
  public Long incoterm_id;

  @StormColumn(orderNum = 330, useOnEdit = false)
  @StormLang(ru = "Страна Грузоотправителя", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class, forceShortPack = true)
  @StormJPA("shipperAddress_country_id")
  public Long shipperCountry_id;

  @StormColumn(orderNum = 340, useOnEdit = false)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long shipper_id;

  @StormColumn(orderNum = 350, useOnEdit = false)
  @StormLang(ru = "Адрес грузоотправителя", en = "Shipper address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class)
  public Long shipperAddress_id;

  @StormColumn(orderNum = 360, useOnEdit = false)
  @StormLang(ru = "Страна Грузополучателя", en = "Country")
  @StormEntityRef(lazyLinkTo = Country.class, forceShortPack = true)
  @StormJPA("receiverAddress_country_id")
  public Long receiverCountry_id;

  @StormColumn(orderNum = 370, useOnEdit = false)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long receiver_id;

  @StormColumn(orderNum = 380)
  @StormLang(ru = "Адрес грузополучателя", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class)
  public Long receiverAddress_id;

  @StormColumn(orderNum = 390, useOnEdit = false)
  @StormLang(ru = "Итого тарных мест, шт.", en = "Total qty")
  public Integer qty;

  @StormColumn(orderNum = 400, useOnEdit = false)
  @StormLang(ru = "Общий вес НЕТТО (кг)", en = "Total net weight")
  public BigDecimal totalNetWeight;

  @StormColumn(orderNum = 410, useOnEdit = false)
  @StormLang(ru = "Общий вес БРУТТО (кг)", en = "Total gross weight")
  public BigDecimal totalGrossWeight;

  @StormColumn(orderNum = 420, useOnEdit = false)
  @StormLang(ru = "Объем (м3)", en = "Volume")
  public BigDecimal volume;

  @StormColumn(orderNum = 430, useOnEdit = false)
  @StormLang(ru = "Общий вес БРУТТО (кг)", en = "Total gross weight")
  public BigDecimal paidWeight;

  @StormColumn(orderNum = 440, useOnEdit = false)
  @StormLang(ru = "Площадь хранения (м2)", en = "Storing area (m2)")
  public BigDecimal storingArea;

  @StormColumn(orderNum = 450, useOnEdit = false)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  public Boolean fragile;

  @StormColumn(orderNum = 460, useOnEdit = false)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  public Boolean proneToBroke;

  @StormColumn(orderNum = 470, useOnEdit = false)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  public Boolean doNotTilt;

  @StormColumn(orderNum = 480, useOnEdit = false)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormEntityRef(lazyLinkTo = DangerClasses.class)
  public Long hazardClass_id;

  @StormColumn(orderNum = 490, useOnEdit = false)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  @StormJPA("numberStackingTiers")
  public Integer numberStackingTiers;

  @StormColumn(orderNum = 500, useOnEdit = false)
  @StormLang(ru = "Минимальная температура, °C", en = "Minimum temperature, °C")
  @StormJPA("temperatureMin")
  public BigDecimal temperatureMin;

  @StormColumn(orderNum = 510, useOnEdit = false)
  @StormLang(ru = "Максимальная температура, °C", en = "Maximum temperature, °C")
  @StormJPA("temperatureMax")
  public BigDecimal temperatureMax;

  @StormColumn(orderNum = 520, useOnEdit = false)
  @StormLang(ru = "Наименование груза", en = "Shipment name")
  public String shipmentName;

  @StormColumn(orderNum = 525, useOnEdit = false)
  @StormLang(ru = "Стоимость груза с НДС", en = "Cost of goods with VAT")
  @StormJPA("costOfGoodsWithoutVAT")
  public BigDecimal costOfGoodsWithVAT;

  @StormColumn(orderNum = 530, useOnEdit = false)
  @StormLang(ru = "Стоимость груза с НДС в рублях", en = "Cost of goods with VAT")
  @StormJPA("costOfGoods")
  public BigDecimal costOfGoodsBasicCurrency;

  @StormColumn(orderNum = 540, useOnEdit = false, useOnTable = false)
  @StormLang(ru = "Валюта", en = "Currency")
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long currency_id;

  @StormColumn(orderNum = 550, useOnEdit = false)
  @StormLang(ru = "Особые отметки", en = "Special notes")
  public String note;

  @StormColumn(orderNum = 560, useOnEdit = false)
  @StormLang(ru = "МВЗ", en = "Cost center")
  @StormEntityRef(lazyLinkTo = CostCenter.class)
  public Long costcenter_id;

  @StormColumn(orderNum = 570, useOnEdit = false)
  @StormLang(ru = "ОАУ", en = "Analytical object")
  @StormEntityRef(lazyLinkTo = AnalyticalObject.class)
  public Long analyticalObject_id;

  @StormColumn(orderNum = 580, useOnEdit = false)
  @StormLang(ru = "Статья БДДС", en = "Cash flow bidget item")
  @StormEntityRef(lazyLinkTo = CashFlowBidgetItem.class)
  public Long cashflowbidgetitem_id;

  @StormColumn(orderNum = 590, useOnEdit = false)
  @StormLang(ru = "Источник финансирования", en = "Funding source")
  @StormEntityRef(lazyLinkTo = FundingSource.class)
  public Long fundingSource_id;

  @StormColumn(orderNum = 600, useOnEdit = false)
  @StormLang(ru = "Идентификатор ГОЗ/ГОС", en = "Government contract")
  public String governmentContracts;

  @StormColumn(orderNum = 610, useOnEdit = false)
  @StormLang(ru = "Тип потребности", en = "Type of need")
  @StormEntityRef(lazyLinkTo = DeliveryObjective.class)
  public Long deliveryObjective_id;

  @StormColumn(orderNum = 620, useOnEdit = false)
  @StormLang(ru = "Собственник имущества", en = "Goods owner")
  @StormEntityRef(lazyLinkTo = GoodsOwner.class)
  public Long goodsOwner_id;

  @StormColumn(orderNum = 625, useOnEdit = false)
  @StormLang(ru = "Компания", en = "Company")
  public String companyCode;

  @StormColumn(orderNum = 630, useOnEdit = false)
  @StormLang(ru = "Программа", en = "Program")
  @StormEntityRef(lazyLinkTo = Classifier.class)
  public Long programClassification_id;

  @StormColumn(orderNum = 640, useOnEdit = false)
  @StormLang(ru = "Проект", en = "Project")
  @StormEntityRef(lazyLinkTo = Classifier.class)
  public Long projectClassification_id;

  @StormColumn(orderNum = 650, useOnEdit = false)
  @StormLang(en = "Customer order", ru = "Номер заказа")
  public String customerorderDesc;

  @StormColumn(orderNum = 660, useOnEdit = false)
  @StormLang(ru = "№ ВС", en = "Customer order line")
  public String colLists;

  @StormColumn(orderNum = 670, useOnEdit = false)
  @StormLang(ru = "Перевыставить затраты", en = "Cost Reclaim")
  public Boolean costReclaim;

  @StormColumn(orderNum = 680, useOnEdit = false)
  @StormLang(ru = "Подразделение заказчика", en = "Customer department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  public Long customerMlmnode_id;

  @StormColumn(orderNum = 690, useOnEdit = false)
  @StormLang(ru = "Контакт заказчика", en = "Customer contact")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long customerContact_id;

  @StormColumn(orderNum = 700, useOnEdit = false)
  @StormLang(ru = "Подразделение ответственного за планирование", en = "Planner department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  public Long plannerMlmnode_id;

  @StormColumn(orderNum = 710, useOnEdit = false)
  @StormLang(ru = "Контакт ответственного за планирование", en = "Planner contact")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long plannerContact_id;

  @StormColumn(orderNum = 720, useOnEdit = false)
  @StormLang(ru = "Подразделение финансового контролера", en = "Comptroller department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  public Long economistMlmnode_id;

  @StormColumn(orderNum = 730, useOnEdit = false)
  @StormLang(ru = "Финансовый контролер", en = "Comptroller")
  public String economist;

  @StormColumn(orderNum = 740, useOnEdit = false)
  @StormLang(ru = "Подразделение отв. исполнителя", en = "Foreman department")
  @StormEntityRef(lazyLinkTo = MlmNode.class)
  public Long foremanMlmnode_id;

  @StormColumn(orderNum = 740, useOnEdit = false)
  @StormLang(ru = "Ответственный исполнитель", en = "Foreman contact")
  public String foremanContact;

  @StormColumn(orderNum = 750, useOnEdit = false)
  @StormLang(ru = "Тип услуги", en = "Document type")
  @StormFixedSelect(enumClass = LeverageDocument.DOCUMENT_TYPE.class)
  public String documentType;

  @StormColumn(orderNum = 760, useOnEdit = false)
  @StormLang(ru = "Сумма услуг в рублях с НДС", en = "Amount in basic currency with tax")
  public BigDecimal totalAmountBasicCurrency;

  @StormColumn(orderNum = 770, useOnEdit = false)
  @StormLang(ru = "Валюта услуг", en = "Currency of services")
  @StormEntityRef(lazyLinkTo = Currency.class)
  public Long servicesCurrency_id;

  @StormColumn(orderNum = 780, useOnEdit = false, useOnTable = false)
  @StormLang(ru = "№ Документа исполнения", en = "#")
  public String docCode;

  @StormColumn(orderNum = 785, useOnEdit = false)
  @StormLang(ru = "№ Документа исполнения", en = "#")
  @StormEntityRef(lazyLinkTo = LeverageDocument.class)
  public Long document_id;

  @StormColumn(orderNum = 790, useOnEdit = false)
  @StormLang(ru = "Дата документа исполнения", en = "Document date")
  public LocalDateTime docDate;

  @StormColumn(orderNum = 800, useOnEdit = false)
  @StormLang(ru = "Исполнитель (ТЭК, хранитель, исполнитель)", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Contractor.class)
  public Long contractor_id;

  @StormColumn(orderNum = 810, useOnEdit = false)
  @StormLang(ru = "Договор с исполнителем (ТЭК, хранитель, исполнитель)", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class)
  public Long contract_id;

  @StormColumn(orderNum = 820, useOnEdit = false)
  @StormLang(ru = "Номер поручения экспедитора", en = "Contractor order number")
  public String contractorOrderNumber;

  @StormColumn(orderNum = 825, useOnEdit = false)
  @StormLang(ru = "Дата Поручения Экспедитору", en = "Contractor notification date")
  public LocalDateTime contractorNotificationDate;

  @StormColumn(orderNum = 830, useOnEdit = false)
  @StormLang(ru = "№ ТН", en = "Waybill number")
  public String waybill;

  @StormColumn(orderNum = 840, useOnEdit = false)
  @StormLang(ru = "Дата ТН", en = "Waybill date")
  public LocalDateTime dateWaybill;

  @StormColumn(orderNum = 850, useOnEdit = false)
  @StormLang(ru = "Вид транспорта", en = "Transportation type")
  @StormEntityRef(lazyLinkTo = TransportationType.class)
  public Long transportationType_id;

  @StormColumn(orderNum = 860, useOnEdit = false)
  @StormLang(ru = "Уведомление ТЭК", en = "Contractor notification")
  public Boolean contractorNotification;

  @StormColumn(orderNum = 870, useOnEdit = false)
  @StormLang(ru = "Собственное исполнение", en = "In-house execution")
  public Boolean inHouseExecution;

  @StormColumn(orderNum = 880, useOnEdit = false)
  @StormLang(ru = "Документы получены (из ДИ )", en = "Documents received")
  public Boolean documentsReceived;

  @StormColumn(orderNum = 890, useOnEdit = false)
  @StormLang(ru = "Закрыто", en = "Is closed")
  public Boolean isClosed;

  @StormColumn(orderNum = 900, useOnEdit = false)
  @StormLang(ru = "Склад отгрузки", en = "Shipping warehouse")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  public Long shippingStockNode_id;

  @StormColumn(orderNum = 910, useOnEdit = false)
  @StormLang(ru = "Склад поставки", en = "Storing warehouse")
  @StormEntityRef(lazyLinkTo = WarehouseLog.class)
  public Long storingStockNode_id;

  @StormColumn(orderNum = 920, useOnEdit = false, useOnTable = false)
  @StormLang(ru = "Хранитель", en = "Keeper")
  @StormEntityRef(lazyLinkTo = ContractorLog.class)
  public Long keeper_id;

  @StormColumn(orderNum = 930, useOnEdit = false)
  @StormLang(ru = "Адрес хранения", en = "Keeper address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class)
  public Long keeperAddress_id;

  @StormColumn(orderNum = 940, useOnEdit = false)
  @StormLang(ru = "Договор хранения", en = "Keeper contract")
  @StormEntityRef(lazyLinkTo = Contract.class)
  public Long keeperContract_id;

  @StormColumn(orderNum = 950, useOnEdit = false)
  @StormLang(ru = "№ Акта приема/отгрузки", en = "Receipt document")
  public String documentReceipt;

  @StormColumn(orderNum = 960, useOnEdit = false)
  @StormLang(ru = "Дата Акта приема/отгрузки", en = "Receipt document date")
  public LocalDateTime dateDocumentReceipt;

  @StormColumn(orderNum = 970, useOnEdit = false)
  @StormLang(ru = "Комментарии/задание", en = "Description")
  public String description;

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    ServiceLeverageDocument documentService = Storm.getBean(ServiceLeverageDocument.class);
    if (mef == null || mef.field_name == null) {
      return false;
    }
    if (mef.field_name.equals("document_id")) {
      documentService.findAndAddMetaEntityRef(this.document_id, this.documentType, refs);
      return true;
    }
    return false;
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    return Arrays.asList(new StormAction<UniversalReportLine>("deleteLines", "Удалить все строки") {

      @Override
      protected ResponseEntity<?> execute(UniversalReportLine model, UserBase usr) {
        Storm.getBean(IDataSource.class).executeInCommonTransaction((entityManager, locale) -> {
          List<UniversalReportLineEntity> lines = entityManager.createQuery("select l from UniversalReportLineEntity l", UniversalReportLineEntity.class).getResultList();
          lines.forEach(entityManager::remove);
          entityManager.flush();
          return true;} , null);
        return BaseController.ok();
      }
    }.assignNeedSelection(false));
  }
}
