package ru.rightstep.logistic.models.scmo_mdm;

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

import org.springframework.context.ApplicationContext;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.mdm.LogisticDefaultsEntity;
import ru.rightstep.scmo.components.services.LangRU;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mlm.Site;
import ru.rightstep.scmo.models.scmo_mlm.SiteType;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;

import static ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults.PACKAGES;
import static ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults.PACKAGES_RU;
import static ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults.PRINTED_FORMS;
import static ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults.PRINTED_FORMS_RU;
import static ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults.DOCUMENT_FORMS;
import static ru.rightstep.logistic.models.scmo_mdm.LogisticDefaults.DOCUMENT_FORMS_RU;
import static ru.rightstep.scmo.models.scmo_pdm.Route.ROUTE_TYPE.LOGISTIC_ROUTE;
import static ru.rightstep.scmo.storm.annotation.StormFieldGroupDef.GroupType.PANE;

@StormFieldGroupDef(fieldGroupName = PACKAGES, ru = PACKAGES_RU, type = PANE, orderNum = 1000)
@StormFieldGroupDef(fieldGroupName = PRINTED_FORMS, ru = PRINTED_FORMS_RU, type = PANE, orderNum = 1001)
@StormFieldGroupDef(fieldGroupName = DOCUMENT_FORMS, ru = DOCUMENT_FORMS_RU, type = PANE, orderNum = 1002)
@StormLang(ru = "Параметры по умолчанию", en = "Logistic defaults")
@StormEntityConfig(disableCreate = true, disableCopy = true, disableEdit = true, disableDelete = true, disableBulkUpdate = true)
@StormCachedEntity
public class LogisticDefaults extends StormEntityJPA<LogisticDefaultsEntity> {

  public static Long DEFAULTS_ID;

  public static final String PACKAGES = "Packages";
  public static final String PACKAGES_RU = " Тарные места";
  public static final String PRINTED_FORMS = "Printed forms";
  public static final String PRINTED_FORMS_RU = "Печатные формы";
  public static final String DOCUMENT_FORMS = "Leverage Documents";
  public static final String DOCUMENT_FORMS_RU = "Документы исполнения";

  public static final String ERR_EMPTY_DEFAULTS = "Default settings are not set.";

  @Override
  public void checkEntityStructure() {
    super.checkEntityStructure();
    LangRU.put(ERR_EMPTY_DEFAULTS, "Для логистики не настроены параметры по умолчанию.");
  }


  @StormColumn(orderNum = 10)
  @StormLang(ru = "Площадка", en = "Site")
  @StormEntityRef(lazyLinkTo = Site.class)
  public Long site_id;

  @StormColumn(orderNum = 20)
  @StormLang(ru = "Вид ТМЦ для эталонных маршрутов", en = "Item type for Standard routes")
  @StormEntityRef(lazyLinkTo = ItemType.class)
  public Long itemtype_id;

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Вид ТМЦ для плеч", en = "Item type for Leverages")
  @StormEntityRef(lazyLinkTo = ItemType.class)
  public Long itemtypeLeverage_id;

  @StormColumn(orderNum = 40)
  @StormLang(ru = "Группа планирования ТМЦ", en = "Item Planning Group")
  @StormEntityRef(lazyLinkTo = ItemPlanningGroup.class)
  public Long itemplanninggroup_id;

  @StormColumn(orderNum = 50)
  @StormLang(ru = "Группа складского учета ТМЦ", en = "Item Inventory Group")
  @StormEntityRef(lazyLinkTo = ItemInventoryGroup.class)
  public Long iteminventorygroup_id;

  @StormColumn(orderNum = 60)
  @StormLang(ru = "Единица измерения", en = "Unit of Measure")
  @StormEntityRef(lazyLinkTo = UnitMeasure.class)
  public Long unitmeasure_id;

  @StormColumn(orderNum = 70)
  @StormLang(ru = "Модель изделия", en = "Model of Item")
  @StormEntityRef(lazyLinkTo = ItemModel.class)
  public Long model_id;

  @StormColumn(orderNum = 80)
  @StormLang(ru = "ТМЦ заявки", en = "Logistics order item")
  @StormEntityRef(lazyLinkTo = Item.class)
  public Long item_id;

  @StormColumn(orderNum = 90)
  @StormLang(ru = "Единица измерения для расчета услуг", en = "Unit of Measure of services")
  @StormEntityRef(lazyLinkTo = UnitMeasure.class)
  public Long unitmeasureService_id;

  @StormColumn(orderNum = 210)
  @StormLang(ru = "Макс. стоимость груза", en = "Maximum cost")
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormValidator(valGE = 0)
  public BigDecimal maxCost = BigDecimal.ZERO;

  @StormColumn(orderNum = 220)
  @StormLang(ru = "Макс. длина тарного места", en = "Maximum length")
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormValidator(valGE = 0)
  public BigDecimal maxLength = BigDecimal.ZERO;

  @StormColumn(orderNum = 230)
  @StormLang(ru = "Макс. ширина тарного места", en = "Maximum width")
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormValidator(valGE = 0)
  public BigDecimal maxWidth = BigDecimal.ZERO;

  @StormColumn(orderNum = 240)
  @StormLang(ru = "Макс. высота тарного места", en = "Maximum height")
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormValidator(valGE = 0)
  public BigDecimal maxHeight = BigDecimal.ZERO;

  @StormColumn(orderNum = 250)
  @StormLang(ru = "Макс. вес тарного места", en = "Maximum weight")
  @StormFieldGroup(fieldGroupName = PACKAGES)
  @StormValidator(valGE = 0)
  public BigDecimal maxWeight = BigDecimal.ZERO;

  @StormColumn(orderNum = 260, widgetType = StormColumn.widget.textArea)
  @StormLang(ru = "Примечание", en = "Note")
  @StormFieldGroup(fieldGroupName = PRINTED_FORMS)
  @StormValidator(stdTypes = StormValidator.StdJS.scrvDescription)
  public String noteDefault;

  @StormColumn(orderNum = 270)
  @StormLang(ru = "Наименование услуги", en = "Service name")
  @StormFieldGroup(fieldGroupName = PRINTED_FORMS)
  @StormValidator(stdTypes = StormValidator.StdJS.scrvDescription)
  public String serviceName;

  @StormColumn(orderNum = 270,useOnEdit = true,useOnTable = true, showOnTable = true)
  @StormLang(ru = "Ограничение отката, дней", en = "Reverse limit, days")
  @StormFieldGroup(fieldGroupName = DOCUMENT_FORMS)
  public Integer reverseLimit;

  private Long oldModel_id;


  public static LogisticDefaults obtain() {
    return LogisticDefaults.findByID(LogisticDefaults.class, DEFAULTS_ID);
  }

  public static LogisticDefaults obtainRO() {
    return LogisticDefaults.findByIDRO(LogisticDefaults.class, DEFAULTS_ID);
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "site_id":
        mef.back_filter_js = "bf().eq('siteType_siteType', '" + SiteType.SITE_TYPE.LOGISTIC_SITE.name() + "').endBf";
        break;
      case "itemtype_id":
      case "itemtypeLeverage_id":
        mef.back_filter_js = "bf().eq('item_type', '" + ItemType.ITEM_TYPE.LOGISTICS_PSEUDOPRODUCTS.name() + "').endBf";
        break;
      case "itemplanninggroup_id":
        mef.back_filter_js = "bf().eq('planning_type', '" + Item.PLANNING_TYPE.APS.name() + "').endBf";
        break;
      case "item_id":
        mef.back_filter_js = "bf().eq('itemtype_itemType', '" + ItemType.ITEM_TYPE.LOGISTICS_PSEUDOPRODUCTS.name() + "').endBf";
        break;
    }
  }

  @Override
  protected List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, Long entId, Contexts contextWp) {
    List<MetaEntityField> mefs = super.overrideCols(usr, cols, colSearch, entId, contextWp);
    if (ScmoTools.isEmptyId(entId)) {
      return mefs;
    }
    // Запрет редактирования только для уже сохраненного значения model_id.
    // Иначе просто не получится сохранить, т.к. нередактируемые поля пропускаются при сохранении см. StormCRUDService::addOrUpdate
    if (Objects.equals(this.oldModel_id, this.model_id)) {
      Boolean modelIsUsed = getDataSource().executeInCommonTransaction((em, l) -> em
          .createQuery("select e.id from RouteRevisionRestrictionModelEntity e where e.model.id = :modelId", Long.class)
          .setParameter("modelId", this.model_id)
          .setMaxResults(1).getResultStream().findAny().isPresent()
        , null);
      if (modelIsUsed) {
        mefs.forEach(col -> {
          if (col.field_name.equals("model_id")) {
            col.use_on_edit = false;
          }
        });
      }
    }
    return mefs;
  }

  @Override
  public Stream<? extends StormEntity> asStream(UserBase usr, String orderBy, Search colSearch) {
    LogisticDefaults logisticDefaults = obtain();
    return Stream.of(logisticDefaults);
  }

  @Override
  public void entity2Model(LogisticDefaultsEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext) throws Exception {
    super.entity2Model(entity, locale, context, em, appContext);
    this.oldModel_id = this.model_id;
  }

  @Override
  public void beforeDelete(HttpServletRequest request, Contexts context, EntityManager entityManager, ApplicationContext appContext, UserBase usr) throws Exception {
    if (Objects.equals(this.id, DEFAULTS_ID)) {
      throw new ApplicationException(StormResult.validationError(StormResult.Action.DELETE, usr, true,
        StormResult.ERR_DELETE_NOT_FOR_CHANGE, null).getLastMessage());
    }
    super.beforeDelete(request, context, entityManager, appContext, usr);
  }

  @Override
  public void afterSave(LogisticDefaultsEntity entity, HttpServletRequest httpRequest, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.afterSave(entity, httpRequest, context, em, appContext, usr);

    if (entity.getItem() != null) {
      boolean hasRoutes = entity.getItem().getRoutes() != null && !entity.getItem().getRoutes().isEmpty();
      boolean hasLogisticRoute = hasRoutes &&
        entity.getItem().getRoutes().stream().anyMatch(r -> LOGISTIC_ROUTE.equals(r.getRouteType()));
      if (!hasLogisticRoute) {
        Route route = new Route();
        route.item_id = this.item_id;
        route.route_type = LOGISTIC_ROUTE.name();
        route.name = LOGISTIC_ROUTE.getRuName();
        route.mlm_nodes = this.site_id != null ? this.site_id.toString() : null; //для создания захода в ревизии
        StormResult res = route.save(usr, false, false, context);
        if (!res.wasSuccessful()) {
          throw new ApplicationException(res.getLastMessage());
        }
      }
    }
  }

}
