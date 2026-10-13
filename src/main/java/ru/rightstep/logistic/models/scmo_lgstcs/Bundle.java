package ru.rightstep.logistic.models.scmo_lgstcs;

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

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.checkerframework.checker.nullness.qual.Nullable;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.core.meta.query.FieldExpression;
import ru.rightstep.core.meta.query.FilterExpression;
import ru.rightstep.core.meta.query.QueryMeta;
import ru.rightstep.core.utils.DateHelper;
import ru.rightstep.core.utils.NumbersHelper;
import ru.rightstep.logistic.domain.entity.lgstcs.*;
import ru.rightstep.logistic.domain.entity.ppm.VoucherLineLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.BundleService;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.logistic.models.scmo_mdm.ContractorContactLookup;
import ru.rightstep.logistic.models.scmo_mdm.ContractorContactPhoneLookup;
import ru.rightstep.logistic.models.scmo_ppm.service.VoucherLogisticService;
import ru.rightstep.scmo.components.base.BaseController;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.domain.entity.ppm.VoucherEntity;
import ru.rightstep.scmo.domain.entity.ppm.VoucherLineEntity;
import ru.rightstep.scmo.interfaces.IOverrideFileToEntitySummary;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.PowerOfAttorneyService;
import ru.rightstep.scmo.models.scmo_mdm.service.StatusService;
import ru.rightstep.scmo.models.scmo_ppm.VoucherLine;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormCache;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.iface.IOverrideMetaEntityRefs;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.lang.Boolean.TRUE;
import static ru.rightstep.logistic.models.scmo_lgstcs.Bundle.*;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.extTable;
import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormFieldGroupDef(fieldGroupName = LINES, ru = "Консолидация")
@StormFieldGroupDef(fieldGroupName = DOCUMENTS, ru = "Документы исполнения")
@StormFieldGroupDef(fieldGroupName = SERVICES, ru = "Детализация")
@StormFieldGroupDef(fieldGroupName = ALL_SERVICES, ru = "Все услуги")
@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = "Тарные места")
@StormFieldGroupDef(fieldGroupName = VOUCHER_LINES, ru = "Строки Актов")
@StormFieldGroupDef(fieldGroupName = GROUP1, ru = "Группа1", type = StormFieldGroupDef.GroupType.PANE, orderNum = 9001, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP2, ru = "Группа2", type = StormFieldGroupDef.GroupType.PANE, orderNum = 9002, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP3, ru = "Группа3", type = StormFieldGroupDef.GroupType.PANE, orderNum = 9003, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP4, ru = "Группа4", type = StormFieldGroupDef.GroupType.PANE, orderNum = 9004, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP5, ru = "Группа5", type = StormFieldGroupDef.GroupType.PANE, orderNum = 9005, collapsable = false, headerless = true)
@StormFieldGroupDef(fieldGroupName = GROUP6, ru = "Группа6", type = StormFieldGroupDef.GroupType.PANE, orderNum = 9006, collapsable = false, headerless = true)
@StormLang(ru = "Пакет", en = "Bundle")
@StormEntityConfig(disableCreate = true, disableCopy = true,
  defaultOrder = @StormDefaultOrder(column = "str_code", isDesc = true))
@StormSmartPack(shortPackRef = true)
public class Bundle extends StormEntityJPA<BundleEntity> implements ITreeView, IOverrideFileToEntitySummary, IOverrideMetaEntityRefs {

  public static final String LINES = "Lines";
  public static final String DOCUMENTS = "Documents";
  public static final String SERVICES = "Services";
  public static final String ALL_SERVICES = "All services";
  public static final String PACKAGES = "Packages";
  public static final String VOUCHER_LINES = "Voucher lines";
  public static final String GROUP1 = "Group1";
  public static final String GROUP2 = "Group2";
  public static final String GROUP3 = "Group3";
  public static final String GROUP4 = "Group4";
  public static final String GROUP5 = "Group5";
  public static final String GROUP6 = "Group6";

  public static final String ERR_EMPTY_DOCUMENT_SERVICES = "The price cannot be confirmed because the Documents %s does not specify the services.";
  public static final String ERR_VOUCHERS_STATUSES = "To update the price, you must set the vouchers %s to edit mode.";

  public static final String ALLOCATE_SERVICES_AMOUNT_ACTION = "allocateServicesAmount";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_EMPTY_DOCUMENT_SERVICES, "Ставка не может быть согласована, так как в Документах Исполнения %s не указаны услуги.");
    LangRU.put(ERR_VOUCHERS_STATUSES, "Для корректировки стоимости услуг необходимо перевести Акты %s на редактирование.");
    LangRU.put(StormEntity.entityActionCode(this.getClass(), ALLOCATE_SERVICES_AMOUNT_ACTION), "Расчет стоимости услуг по тарным местам", "Allocate services amount by package");
  }


  @StormColumn(orderNum = 10, useOnEdit = false, useInSingleString = true, useOnLookup = true)
  @StormLang(ru = "Номер пакета", en = "Bundle number")
  @StormTBD(prefix = "'К_'")
  @StormJPA("code")
  @StormValidator(screenRequired = true)
  public String str_code;

  @StormColumn(orderNum = 20, useOnEdit = false)
  @StormLang(ru = "Статус пакета", en = "Bundle status")
  @StormEntityRef(lazyLinkTo = Status.class)
  @StormValidator(screenRequired = true)
  public Long status_id = Storm.getBean(StatusService.class).getInitStatusId();

  @StormColumn(orderNum = 30, refreshFormOnChange = true)
  @StormLang(ru = "ТЭК", en = "Contractor")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!is_logistic', true).endBf")
  public Long contractor_id;

  @StormColumn(orderNum = 40)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).eqUnq('!isActual', true).endBf")
  public Long contract_id;

  @StormColumn(orderNum = 45, useOnEdit = false)
  @StormLang(ru = "Основной договор", en = "Main contract")
  @StormEntityRef(lazyLinkTo = Contract.class)
  @StormJPA("contract_mainContract_id")
  public Long mainContract_id;

  @StormColumn(orderNum = 50)
  @StormLang(ru = "Поручение экспедитору", en = "Contractor order number")
  public String contractorOrderNumber;

  @StormColumn(orderNum = 60)
  @StormLang(ru = "Уведомление ТЭК", en = "Contractor notification")
  public Boolean contractorNotification = false;

  @StormColumn(orderNum = 50, useOnEdit = false,
          widgetType = StormColumn.widget.datepicker,
          widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Дата Поручения экспедитору", en = "Contractor notification date")
  public LocalDateTime contractorNotificationDate;

  @StormColumn(orderNum = 70, refreshFormOnChange = true)
  @StormLang(ru = "Контакт ТЭК (исполнителя)", en = "Contact")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, forceShortPack = true,
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.contractor_id)" +
      ".eqUnq('!driver', false)" +
      ".eqUnq('!obsoleted', false)" +
      ".endBf")
  public Long contractorContact_id;

  @StormColumn(orderNum = 80, showOnTable = false)
  @StormLang(ru = "Телефон отв. исполнителя ТЭК", en = "Phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhone.class, isMultiple = true, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.contractorContact_id).eqUnq('!obsoleted', false).endBf")
  public String contractorPhones_ids;

  @StormColumn(orderNum = 90, showOnTable = false)
  @StormLang(ru = "E-mail отв. исполнителя ТЭК", en = "E-mail")
  @StormEntityRef(lazyLinkTo = ContractorContactEmail.class, isMultiple = true, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.contractorContact_id).eqUnq('!obsoleted', false).endBf")
  public String contractorEmails_ids;

  @StormColumn(orderNum = 100, refreshFormOnChange = true)
  @StormLang(ru = "Подписант ТЭК (исполнителя)", en = "Signatory")
  @StormEntityRef(lazyLinkTo = ContractorContact.class, forceShortPack = true,
    backFilterJS = "bf()" +
      ".eqUnq('!contractor_id', O.contractor_id)" +
      ".eqUnq('!authorized_person', true)" +
      ".endBf")
  public Long contractorsignatory_id;

  @StormColumn(orderNum = 110)
  @StormLang(ru = "Доверенность ТЭК (исполнителя)", en = "Mandate")
  @StormEntityRef(lazyLinkTo = ContractorContactPowerOfAttorney.class, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!contractorcontact_id', O.contractorsignatory_id).endBf")
  public Long contractormandate_id;

  @StormColumn(orderNum = 120, refreshFormOnChange = true,
    widgetParms = @StormWidgetParams(create = true))
  @StormLang(ru = "ФИО водителя", en = "Driver's full name")
  @StormEntityRef(lazyLinkTo = ContractorContactLookup.class, forceShortPack = true,
    backFilterJSGetter = "driverContactBackFilterJS")
  public Long driverContact_id;

  public String getDriverContactBackFilterJS() {
    String ret;
    String bf = "bf().eqUnq('!contractor_id', %s || 0).eqUnq('!driver', true).eqUnq('!obsoleted', false).endBf";
    if (TRUE.equals(this.ownTransport)) {
      // если атрибут ДИ Собственный транспорт = ДА, то Контактное лицо выбирать у Контрагента = Контрагент Площадки Подразделения отв. исполнителя.
      ret = "O.foreman_mlmNode_site_contractor_id";
    } else {
      // если атрибут ДИ Собственный транспорт = НЕТ, то Контактное лицо выбирать у Контрагента = ТЭК (исполнитель).
      ret = "O.contractor_id";
    }
    ret = String.format(bf, ret);
    return ret;
  }

  @StormColumn(orderNum = 130,
    widgetParms = @StormWidgetParams(create = true))
  @StormLang(ru = "Телефон водителя", en = "Driver's phone")
  @StormEntityRef(lazyLinkTo = ContractorContactPhoneLookup.class, isMultiple = true, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!contractorContact_id', O.driverContact_id || 0).eqUnq('!obsoleted', false).endBf")
  public String driverPhones_ids;

  @StormColumn(orderNum = 140,
    widgetParms = @StormWidgetParams(create = true))
  @StormLang(ru = "№ а/м", en = "Vehicle no.")
  @StormEntityRef(lazyLinkTo = TransportFleet.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf",
    lookupShowColumns = {"name","stateNumber"})
  @StormJPA("transportfleet_id")
  public Long transportfleet_id;

  @StormColumn(orderNum = 150)
  @StormLang(ru = "Номер Акта", en = "Receipt document")
  public String documentReceipt;

  @StormColumn(orderNum = 160)
  @StormLang(ru = "Дата Акта", en = "Receipt document date")
  public LocalDateTime dateDocumentReceipt;

  @StormColumn(orderNum = 170, showOnTable = false)
  @StormLang(ru = "№ ТН", en = "Waybill number")
  public String waybill;

  @StormColumn(orderNum = 180, showOnTable = false,
    widgetParms = @StormWidgetParams(castTo = StormWidgetParams.CastToOption.startOf))
  @StormLang(ru = "Дата ТН", en = "Waybill date")
  public LocalDateTime dateWaybill;

  @StormColumn(orderNum = 205, useOnEdit = false,
    widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME))
  @StormLang(ru = "Дата отгрузки (план)", en = "Start date")
  @StormJPA(value = "dateStart", fieldExpression = @StormJPAFunction(
    expression = "(select min(doc.view.dateStart) from LeverageDocumentEntity doc where doc.bundle.id = {0}) ",
    fields = "id"))
  public LocalDateTime dateStart;

  @StormColumn(orderNum = 210, useOnEdit = false,
    widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME))
  @StormLang(ru = "Дата отгрузки (факт)", en = "Actual start date")
  @StormJPA(value = "dateActualStart", fieldExpression = @StormJPAFunction(
    expression = "(select min(doc.dateActualStart) from LeverageDocumentEntity doc where doc.bundle.id = {0}) ",
    fields = "id"))
  public LocalDateTime dateActualStart;

  @StormColumn(orderNum = 225, useOnEdit = false,
    widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME))
  @StormLang(ru = "Дата доставки (план)", en = "Due date")
  @StormJPA(value = "dateDue", fieldExpression = @StormJPAFunction(
    expression = "(select max(doc.view.dateDue) from LeverageDocumentEntity doc where doc.bundle.id = {0}) ",
    fields = "id"))
  public LocalDateTime dateDue;

  @StormColumn(orderNum = 230, useOnEdit = false,
    widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME))
  @StormLang(ru = "Дата доставки (факт)", en = "Actual end date")
  @StormJPA(value = "dateActualEnd", fieldExpression = @StormJPAFunction(
    expression = "(select max(doc.dateActualEnd) from LeverageDocumentEntity doc where doc.bundle.id = {0}) ",
    fields = "id"))
  public LocalDateTime dateActualEnd;

  @StormColumn(orderNum = 250)
  @StormLang(ru = "Ответственный исполнитель", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class, forceShortPack = true)
  public Long foreman_id;

  @StormColumn(orderNum = 253, refreshFormOnChange = true)
  @StormLang(ru = "Подписант ответственного", en = "Foreman signatory")
  @StormEntityRef(
    lazyLinkTo = ContractorContact.class, forceShortPack = true,
    backFilterJS = "bf()"
      + ".eqUnq('!contractor_id', O.foreman_mlmNode_site_contractor_id)"
      + ".eqUnq('!authorized_person', true)"
      + ".eqUnq('!obsoleted', false)"
      + ".endBf"
  )
  public Long foremansignatory_id;

  @StormColumn(orderNum = 254)
  @StormLang(ru = "Доверенность ответственного", en = "Foreman mandate")
  @StormEntityRef(
    lazyLinkTo = ContractorContactPowerOfAttorney.class, forceShortPack = true,
    backFilterJS = "bf().eqUnq('!contractorcontact_id', O.foremansignatory_id).endBf"
  )
  public Long foremanmandate_id;

  @StormColumn(orderNum = 260, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormEntityRef(lazyLinkTo = ContractorLog.class, forceShortPack = true)
  public Long shipper_id;

  @StormColumn(orderNum = 270, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Адрес отгрузки", en = "Shipper address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class, forceShortPack = true)
  public Long shipperAddress_id;

  @StormColumn(orderNum = 280, useOnEdit = false, isPersisted = false)
  @StormEntityRef(lazyLinkTo = ContractorLog.class, forceShortPack = true)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  public Long receiver_id;

  @StormColumn(orderNum = 290, useOnEdit = false,isPersisted = false)
  @StormLang(ru = "Адрес доставки", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class, forceShortPack = true)
  public Long receiverAddress_id;

  @StormColumn(orderNum = 300, useOnEdit = false)
  @StormLang(ru = "Собственный транспорт", en = "Own transport")
  @StormJPA(value = "ownTransport", fieldExpression = @StormJPAFunction(
    expression = "(select case when count(doc) > 0 then true else false end " +
      "from LeverageDocumentEntity doc where doc.bundle.id = {0} and doc.ownTransport = true) ", fields = "id"))
  public Boolean ownTransport = false;

  @StormColumn(orderNum = 310, useOnEdit = false)
  @StormLang(ru = "Документы исполнения", en = "Documents")
  @StormEntityRef(lazyLinkTo = TransportationDocument.class, isMultiple = true, forceShortPack = true)
  public String documents_ids;

  @StormColumn(orderNum = 770)
  @StormLang(ru = "Ставка согласована", en = "Price confirmed")
  public Boolean priceconfirmed = false;

  @StormColumn(orderNum = 1000, widgetType = textArea)
  @StormLang(ru = "Комментарии", en = "Comments")
  public String reportWorkDone;


  @StormColumn(orderNum = 1010, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      contexts = @StormContext(
        context = @StormContextItem(
          key = TransportationDocumentLine.CONTEXT_MODE, value = TransportationDocumentLine.DISABLE_EDIT)),
      links = @StormEntityRef(
        lazyLinkTo = TransportationDocumentLine.class,
        backFilterJS = "bf().eqUnq('!bundle_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = LINES)
  @StormLang(ru = "Консолидация", en = "Transportation document lines")
  public String lines;

  @StormColumn(orderNum = 1020, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = TransportationDocumentVisible.class,
        backFilterJS = "bf().eqUnq('!bundle_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = DOCUMENTS)
  @StormLang(ru = "Документы исполнения", en = "Documents")
  public String documents;

  @StormColumn(orderNum = 1030, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = ServiceOfBundleGenerate.class,
        backFilterJS = "bf().eqUnq('!bundle_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = SERVICES)
  @StormLang(ru = "Детализация", en = "Services")
  public String services;

  @StormColumn(orderNum = 1035, showOnTable = false, isPersisted = false, useOnEdit = false,
          widgetType = extTable,
          widgetParms = @StormWidgetParams(
                  links = @StormEntityRef(
                          lazyLinkTo = ServiceOfBundleAndDoc.class,
                          backFilterJS = "bf().eqUnq('!bundle_id', O.id).endBf"
                  )
          )
  )
  @StormFieldGroup(fieldGroupName = ALL_SERVICES)
  @StormLang(ru = "Все услуги", en = "All services")
  public String allServices;

  @StormColumn(orderNum = 1040, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = LeverageDocumentPackage.class,
        backFilterJS = "bf().eqUnq('!bundle_id', O.id).eqUnq('!isObsolete', false).endBf" //TODO после выполнения #18647 условие для isObsolete будет излишним, убрать
      )
    )
  )
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormLang(ru = "Тарные места", en = "Packages")
  public String packages;

  @StormColumn(orderNum = 1050, showOnTable = false, isPersisted = false, useOnEdit = false,
    widgetType = extTable,
    widgetParms = @StormWidgetParams(
      links = @StormEntityRef(
        lazyLinkTo = VoucherLine.class,
        backFilterJS = "bf().eqUnq('!bundle_id', O.id).endBf"
      )
    )
  )
  @StormFieldGroup(fieldGroupName = VOUCHER_LINES)
  @StormLang(ru = "Строки Актов", en = "Voucher lines")
  public String voucherLines;


  /* Служебные поля */

  @StormColumn(useOnTable = false, useOnEdit = false)
  @StormJPA("foreman_mlmNode_view_site_contractor_id")
  public Long foreman_mlmNode_site_contractor_id;

  /** Дата, на которую проверяется срок действия доверенности */
  @StormColumn(useOnTable = false, useOnEdit = false, isPersisted = false)
  public LocalDateTime mandateCheckDate;

  public LocalDateTime getMandateCheckDate() {
    return this.created_at;
  }

  /** Обновить данные в связанных ДИ */
  public boolean updateDocuments = true;


  public List<TransportationDocument> lstTransportationDocument() {
    return StormEntity.asList(TransportationDocument.class, null, "",
      new Search().eqUnquoted("bundle_id", this.id));
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    IDataSource ds = getDataSource();

    if (ScmoTools.isNotEmptyId(entId)) {
      boolean editDocFields = ds.executeInCommonTransaction((em, l) -> Optional
        .ofNullable(em.find(BundleEntity.class, entId))
        .map(BundleEntity::getDocuments)
        .filter(docs -> docs.size() != 1)
        .isPresent(), null);
      boolean editPriceconfirmed = editDocFields && !ds.executeInCommonTransaction((em, l) -> Optional
        .ofNullable(em.find(BundleEntity.class, entId))
        .filter(bundle -> bundle.getVoucherLines().stream()
          .anyMatch(line
            -> line.getVoucher() != null
            && line.getVoucher().getStatus() != null
            && line.getVoucher().getStatus().compareToMaxInternalFlag(Status.InternalFlags.IS_NEW) > 0
            && line.getVoucher().getStatus().compareToMaxInternalFlag(Status.InternalFlags.IS_OBSOLETE) < 0))
        .isPresent(), null);
      mefs.forEach(col -> {
        switch (col.field_name) {
          case "contractor_id":
          case "contract_id":
          case "contractorNotification":
          case "contractorOrderNumber":
          case "contractorContact_id":
          case "contractorEmails_ids":
          case "contractorPhones_ids":
          case "contractorsignatory_id":
          case "waybill":
          case "dateWaybill":
          case "dateActualStart":
          case "dateActualEnd":
          case "foreman_id":
          case "foremansignatory_id":
            col.use_on_edit = editDocFields && col.use_on_edit;
            break;
          case "priceconfirmed":
            col.use_on_edit = editPriceconfirmed && col.use_on_edit;
            break;
          case "foremanmandate_id":
            col.use_on_edit = editDocFields && this.foremansignatory_id != null && col.use_on_edit;
            break;
          case "contractormandate_id":
            col.use_on_edit = editDocFields && this.contractorsignatory_id != null && col.use_on_edit;
            break;
          case "driverContact_id":
          case "driverPhones_ids":
          case "transportfleet_id":
            col.use_on_edit = (editDocFields || TRUE.equals(this.ownTransport)) && col.use_on_edit;
            break;
        }
      });
    }
    return mefs;
  }

  @Override
  public List<MetaEntityField> refreshOnDataChange(String fieldName, UserBase usr, Search search, StormWidgetParamsMeta.Contexts contextWp) {
    List<MetaEntityField> cols = super.refreshOnDataChange(fieldName, usr, search, contextWp);
    switch (fieldName) {
      case "contractorsignatory_id":
        this.contractormandate_id = null;
        break;
      case "contractor_id":
        this.contract_id = null;
        this.contractorContact_id = null;
        this.contractorEmails_ids = null;
        this.contractorPhones_ids = null;
        this.contractorsignatory_id = null;
        this.contractormandate_id = null;
        this.driverContact_id = null;
        this.driverPhones_ids = STR_EMPTY;
        this.transportfleet_id = null;
        break;
      case "contractorContact_id":
        if (this.contractorContact_id == null) {
          this.contractorEmails_ids = null;
          this.contractorPhones_ids = null;
        } else {
          this.contractorEmails_ids = Optional.ofNullable(ContractorContactEmail.getDefaultRecordId(this.contractorContact_id)).map(Object::toString).orElse(null);
          this.contractorPhones_ids = Optional.ofNullable(ContractorContactPhone.getDefaultRecordId(this.contractorContact_id)).map(Object::toString).orElse(null);
        }
        break;
      case "driverContact_id":
        this.driverPhones_ids = Optional.ofNullable(ContractorContactPhone.getDefaultRecordId(this.driverContact_id)).map(Object::toString).orElse(null);
        break;
      case "foremansignatory_id":
        this.foremanmandate_id = null;
        break;
    }
    cols.parallelStream().forEach(col -> {
      switch (col.field_name) {
        case "contractormandate_id":
          col.use_on_edit = col.use_on_edit && this.contractorsignatory_id != null;
          break;
        case "foremanmandate_id":
          col.use_on_edit = col.use_on_edit && this.foremansignatory_id != null;
          break;
      }
    });
    return cols;
  }

  @Override
  protected void afterEntityLoad(EntityManager em, List<? extends BundleEntity> entities, Search search) {
    super.afterEntityLoad(em, entities, search);
    int limit = 15000;
    List<Long> ids = entities.stream().limit(limit).map(EntityBase::getId).collect(Collectors.toList());
    if (ids.isEmpty()) {
      ids = new ArrayList<>();
      ids.add(NumbersHelper.EMPTY_ID);
    }
    em.createQuery("select e from BundleEntity e " +
        "left join fetch e.documents " +
        "left join fetch e.contractorContact " +
        "where e.id in (:ids) ", BundleEntity.class)
      .setParameter("ids", ids)
      .getResultList();
    em.createQuery("select e from LeverageDocumentServiceEntity e " +
        "join fetch e.document doc " +
        "join fetch doc.bundle bundle " +
        "where bundle.id in (:ids)", LeverageDocumentServiceEntity.class)
      .setParameter("ids", ids)
      .getResultList();
    em.createQuery("select e from BundleEntity e " +
        "left join fetch e.contractorPhones contractorPhones " +
        "left join fetch contractorPhones.contractorContact " +
        "where e.id in (:ids) ", BundleEntity.class)
        .setParameter("ids", ids)
        .getResultList();
    em.createQuery("select e from BundleEntity e " +
        "left join fetch e.contractorEmails contractorEmails " +
        "left join fetch contractorEmails.contractorContact " +
        "where e.id in (:ids) ", BundleEntity.class)
        .setParameter("ids", ids)
        .getResultList();
  }

  @Override
  public void validateBeforeSave(BundleEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    StormResult res;

    if (!this.isJustCreated) {
      if (TRUE.equals(this.priceconfirmed) && !TRUE.equals(entity.getPriceconfirmed()) &&
        CollectionUtils.isNotEmpty(entity.getDocuments())) {
        String errdocs = entity.getDocuments().stream()
          .filter(doc
            -> doc.getLeverageDocumentServices() == null
            || doc.getLeverageDocumentServices().isEmpty())
          .map(LeverageDocumentEntity::getCode)
          .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
        if (StringUtils.isNotBlank(errdocs)) {
          res = StormResult.validationError(StormResult.Action.SAVE, usr, true,
            ERR_EMPTY_DOCUMENT_SERVICES, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString(), errdocs);
          throw new ApplicationException(res);
        }
      }
      if (!TRUE.equals(this.priceconfirmed) && TRUE.equals(entity.getPriceconfirmed()) &&
        CollectionUtils.isNotEmpty(entity.getVoucherLineLogisticSet())) {
        String voucherCodes = entity.getVoucherLineLogisticSet().stream()
          .map(VoucherLineLogisticEntity::getVoucherLine).filter(Objects::nonNull)
          .map(VoucherLineEntity::getVoucher)
          .filter(v -> v != null &&
            v.getStatus() != null && !v.getStatus().getIsStopped() && !v.getStatus().getIsNew())
          .map(VoucherEntity::getCode)
          .sorted().collect(Collectors.joining(STR_COMMA_SPACE));
        if (StringUtils.isNotBlank(voucherCodes)) {
          res = StormResult.validationError(StormResult.Action.SAVE, usr, true,
            ERR_VOUCHERS_STATUSES, StormResult.STR_CHECK_AND_REPLY, this.presentAsSingleString(), voucherCodes);
          throw new ApplicationException(res);
        }

        getVoucherLogisticService().deleteBundleVoucherLines(this.id, usr);
      }
    }

    List<TransportationDocument> docs = lstTransportationDocument();
    boolean docsCompleted = !docs.isEmpty() && docs.stream()
      .map(doc -> StormEntity.findByIDRO(Status.class, doc.status_id))
      .allMatch(s -> s != null && s.is_completed);
    if (docsCompleted) {
      Long statusProcessingId = StormCache.findIDByStr(Status.class, Status.PROCESSING);
      Long statusCompletedId = StormCache.findIDByStr(Status.class, Status.COMPLETED);
      if (statusCompletedId == null) {
        throw new ApplicationException(LangRU.get(StatusTransition.ERR_STATUS_COMPLETED));
      }
      if (TRUE.equals(this.priceconfirmed)) {
        this.status_id = statusCompletedId;
      } else {
        if (statusProcessingId == null) {
          throw new ApplicationException(LangRU.get(StatusTransition.ERR_STATUS_PROCESSING));
        }
        if (statusCompletedId.equals(this.status_id)) {
          this.status_id = statusProcessingId;
        }
      }
    }

  // Проверки, если меняем непосредственно в Пакете.
  // В противном случае проверки выполняются в ДИ.
    if (this.updateDocuments) {
      if (this.foremansignatory_id == null) {
        this.foremanmandate_id = null;
      }
      if (this.foremanmandate_id != null &&
        (entity.getForemanmandate() == null || !Objects.equals(this.foremanmandate_id, entity.getForemanmandate().getId()))) {
        PowerOfAttorneyService poaService = Storm.getBean(PowerOfAttorneyService.class);
        LocalDateTime checkDate = ScmoTools.coalesce(this.mandateCheckDate, this.created_at);
        Boolean checkOk = poaService.checkPowerOfAttorney(this.foremanmandate_id, checkDate);
        if (!checkOk) {
          String msg = String.format("На дату %s срок действия доверенности истекает.",
            DateHelper.dateToString(checkDate, DateHelper.DATETIME_FORMAT_DD_MM_YYYY));
          throw new ApplicationException(msg);
        }
      }
//      boolean oldNotification = entity.getContractorNotification() != null && entity.getContractorNotification();
//      boolean newNotification = this.contractorNotification != null && this.contractorNotification;
//      if (!oldNotification && newNotification) {
//        this.contractorNotificationDate = this.contractorNotificationDate != null //установили дату вместе с установлением Уведомления ТЭК
//          ? this.contractorNotificationDate : LocalDateTime.now();
//      } else {
//        this.contractorNotificationDate = newNotification ? this.contractorNotificationDate : null;
//      }
    }
//    this.contractorNotificationDate = this.contractorNotification != null && this.contractorNotification ? LocalDateTime.now() : null;
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
  }

  @Override
  public void afterSave(BundleEntity entity, HttpServletRequest httpRequest, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(entity, httpRequest, context, em, appContext, usr);

    if (updateDocuments) {
      List<TransportationDocument> documents = lstTransportationDocument();
      for (TransportationDocument doc : documents) {
        doc.contractor_id = this.contractor_id;
        doc.contract_id = this.contract_id;
        doc.contractorOrderNumber = this.contractorOrderNumber;
        doc.contractorNotification = this.contractorNotification;
        doc.contractorNotificationDate = this.contractorNotificationDate;
        doc.contractorContact_id = this.contractorContact_id;
        doc.contractorPhones_ids = this.contractorPhones_ids;
        doc.contractorEmails_ids = this.contractorEmails_ids;
        doc.contractorsignatory_id = this.contractorsignatory_id;
        doc.contractormandate_id = this.contractormandate_id;
        doc.driverContact_id = this.driverContact_id;
        doc.driverPhones_ids = this.driverPhones_ids;
        doc.transportfleet_id = this.transportfleet_id;
        doc.foreman_id = this.foreman_id;
        doc.foremansignatory_id = this.foremansignatory_id;
        doc.foremanmandate_id = this.foremanmandate_id;
        doc.documentReceipt = this.documentReceipt;
        doc.dateDocumentReceipt = this.dateDocumentReceipt;
        doc.priceconfirmed = this.priceconfirmed;
        doc.updateBundle = false;
        StormResult res = doc.save(usr, false, false, context);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res);
        }
      }
    }

    if (!this.isJustCreated && TRUE.equals(this.priceconfirmed)) {
      Bundle dbBundle = StormEntity.findByIDInNewTransRO(Bundle.class, this.id);
      if (dbBundle != null) {
        if (!TRUE.equals(dbBundle.priceconfirmed)) {
          getServiceLeverageDocument().allocateServicesAmountByPackage(this.id, null, usr);
        }
        if (entity.getStatus() != null && entity.getStatus().getIsCompleted()) {
          boolean dbUnCompleted = StormEntity.byIDRO(Status.class, dbBundle.status_id)
            .filter(s -> !s.is_completed).isPresent();
          if (dbUnCompleted) {
            getVoucherLogisticService().syncBundleVoucherLines(this.id, usr);
          }
        }
      }
    }
  }

  @Override
  protected Boolean insteadOfDelete(StormEntity model, EntityManager em, ApplicationContext appContext) {
    if (this.isFromCRUD) {
      BundleEntity bundle = em.find(BundleEntity.class, this.id);
      if (bundle != null) {
        em.refresh(bundle); //если ДИ удалили из Пакета в этой же транзакции, то список ДИ может быть не пуст
        if (bundle.getDocuments() == null || bundle.getDocuments().isEmpty()) {
          BundleService bundleService = Storm.getBean(BundleService.class);
          UserBase usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
          bundleService.deleteEmptyBundles(Collections.singletonList(this.id), usr);
          return true; //!!! Означает не вызывать стандартную операцию удаления
        }
      }
    }
    return super.insteadOfDelete(model, em, appContext);
  }

  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs) {
    return getBundleService().overrideMetaEntityRefs(mef, refs, this);
  }

  @Override
  public List<StormAction<?>> getAvailableActions(@Nullable UserBase usr) {
    List<StormAction<?>> actions = new ArrayList<>();
    ServiceLeverageDocument serviceDoc = getServiceLeverageDocument();

    StormAction<?> action = new StormAction<Bundle>(
      ALLOCATE_SERVICES_AMOUNT_ACTION,
      new DefaultMessageSourceResolvable(StormEntity.entityActionCode(this.getClass(), ALLOCATE_SERVICES_AMOUNT_ACTION))) {

      @Override
      protected ResponseEntity<?> execute(Bundle model, UserBase usr) {
        try {
          serviceDoc.allocateServicesAmountByPackageAction(model.id, null, usr);
          return BaseController.ok();
        } catch (Exception ex) {
          log.error(ex.getLocalizedMessage(), ex);
          ApplicationException aex = new ApplicationException(ex.getLocalizedMessage(), ex);
          return BaseController.internalServerError(usr, false, aex);
        }
      }
    };
    actions.add(action);

    return actions;
  }

  @JsonIgnore
  private static BundleService getBundleService() {
    return Storm.getBean(BundleService.class);
  }

  @JsonIgnore
  private static VoucherLogisticService getVoucherLogisticService() {
    return Storm.getBean(VoucherLogisticService.class);
  }

  @JsonIgnore
  private static ServiceLeverageDocument getServiceLeverageDocument() {
    return Storm.getBean(ServiceLeverageDocument.class);
  }

  @Override
  public QueryMeta createJPAQueryMeta(Search colSearch, String orderBy) {
    Search search = colSearch != null ? colSearch.clone() : new Search();
    Long documentId = search.getSearchElementLongValue("!documentId");
    Long logisticsorderId = search.getSearchElementLongValue("!logisticsorderId");
    Long voucherId = search.getSearchElementLongValue("!voucherId");
    QueryMeta meta = super.createJPAQueryMeta(search, orderBy);
    if (documentId != null) {
      FilterExpression fltExp = FilterExpression.free(
        new FieldExpression(
          "exists (select 1 from LeverageDocumentEntity doc " +
            "where doc.bundle.id = {0} and doc.id = :docId)", "id")
      );
      meta.putBindingParms("docId", documentId);
      meta.attachFilterAnd(fltExp);
    }
    if (logisticsorderId != null) {
      FilterExpression fltExp = FilterExpression.free(
        new FieldExpression(
          "exists (select 1 from LeverageDocumentLineEntity line " +
            "join line.jobComponentLogistic.jobcomponent jc " +
            "where line.document.bundle.id = {0} and jc.primarydemand.id = :loId)", "id")
      );
      meta.putBindingParms("loId", logisticsorderId);
      meta.attachFilterAnd(fltExp);
    }
    if (voucherId != null) {
      FilterExpression fltExp = FilterExpression.free(
        new FieldExpression(
          "exists (select 1 from VoucherLineLogisticEntity vll " +
            "join vll.voucherLine vline " +
            "where vll.bundle.id = {0} and vline.voucher.id = :voucherId)", "id")
      );
      meta.putBindingParms("voucherId", voucherId);
      meta.attachFilterAnd(fltExp);
    }
    return meta;
  }

  @Override
  public Map<Class<? extends StormEntity>, List<StormEntity>> buildLinkedObjectList() {
    Map<Class<? extends StormEntity>, List<StormEntity>> map = new HashMap<>();

    Search search = new Search().eqUnquoted("!bundle_id", this.getId());

    //1. Тарные места
    List<StormEntity> pckList = StormEntity.asStream(LeverageDocumentPackage.class, null, "", search.clone())
      .collect(Collectors.toList());
    map.put(LeverageDocumentPackage.class, pckList);

    //2. ДИ
    List<StormEntity> docList = StormEntity.asStream(TransportationDocument.class, null, "", search.clone())
      .collect(Collectors.toList());
    map.put(TransportationDocument.class, docList);

    return map;
  }

  public List<ServiceOfBundle> lstServiceOfBundle() {
    return StormEntity.asList(ServiceOfBundle.class, null, "",
      new Search().eqUnquoted("bundle_id", this.id));
  }

  @Override
  public ITreeView findParent() {
    return null;
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    Stream<ITreeView> res = lstServiceOfBundle()
      .stream()
      .map(s -> s);
    return res;
  }

  @Override
  public boolean getParentContext() {
    return false;
  }
}
