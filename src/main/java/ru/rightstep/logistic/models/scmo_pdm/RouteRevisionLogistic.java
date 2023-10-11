package ru.rightstep.logistic.models.scmo_pdm;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.pdm.RouteRevisionLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.IClassifierService;
import ru.rightstep.scmo.models.scmo_pdm.Route;
import ru.rightstep.scmo.models.scmo_pdm.RouteRevision;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormEntityConfigMeta;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.persistence.EntityManager;
import java.util.*;

public class RouteRevisionLogistic extends AbstractStormExtension<RouteRevision> {

  @StormColumn(orderNum = 30, useOnTable = false)
  @StormLang(ru = "Номер маршрута", en = "Route number")
  public String str_code;

  @StormColumn(orderNum = 60, useOnCreate = true, useOnCopy = true)
  @StormValidator(required = true, screenRequired = true)
  @StormEntityRef(lazyLinkTo = LogisticsOrderType.class)
  @StormLang(ru = "Вид заявки", en = "Order_type")
  public Long logisticOrderType_id;

  @StormColumn(orderNum = 70, useOnCreate = true, useOnCopy = true)
  @StormValidator(required = true, screenRequired = true)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  public Long shipper_id;

//  @StormColumn(orderNum = 70, useOnCreate = true, useOnCopy = true)
//  @StormValidator(required = true, screenRequired = true)
//  @StormEntityRef(lazyLinkTo = .class)
//  @StormLang(ru = "Адрес отгрузки", en = "Address for dispatch")
//  public Long address_for_dispatch_id;

//  @StormColumn(orderNum = 80, useOnCreate = true, useOnCopy = true)
//  @StormValidator(required = true, screenRequired = true)
//  @StormEntityRef(lazyLinkTo = .class)
//  @StormLang(ru = "Страна", en = "Сountry of dispatch")
//  public Long country_of_dispatch_id;

  @StormColumn(orderNum = 100, useOnCreate = true, useOnCopy = true)
  @StormValidator(required = true, screenRequired = true)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  public Long receiver_id;

//  @StormColumn(orderNum = 110, useOnCreate = true, useOnCopy = true)
//  @StormValidator(required = true, screenRequired = true)
//  @StormEntityRef(lazyLinkTo = .class)
//  @StormLang(ru = "Адрес доставки", en = "Delivery address")
//  public Long delivery_address_id;

//  @StormColumn(orderNum = 120, useOnCreate = true, useOnCopy = true)
//  @StormValidator(required = true, screenRequired = true)
//  @StormEntityRef(lazyLinkTo = .class)
//  @StormLang(ru = "Страна", en = "Receiving country")
//  public Long receiving_country_id;

  @StormColumn(orderNum = 110, widgetType = StormColumn.widget.treeselect,
          widgetParms = @StormWidgetParams(
                  iconConfig = @StormIconConfig(showIconGetter = "hasLogisticClassificationAttributes")
          )
  )
  @StormCrudLookup(
          hasRecord = true,
          titleGetter = "logisticClassification_name",
          links = {
                  @StormEntityRef(
                          lazyLinkTo = ClassifierAttrEntityValueComplex.class,
                          backFilterJS = "bf().eqUnq('!classifier_id', O.logisticClassification_id).eqUnq('!entity_id', O.id).endBf",
                          showDetailedView = true,
                          tabLang = @StormLang(ru = "Значения параметров", en = "Value of parameters")
                  )
          }
  )
  @StormEntityRef(lazyLinkTo = Classifier.class, backFilterJS = "bf().eq('!parent_code', 'LOGISTIC_ROUTE').endBf")
  @StormLang(ru = "Конфигуратор логистических маршрутов", en = "Logistic route conf")
  public Long logisticClassification_id;

  public boolean getHasLogisticClassificationAttributes() {
    if (this.id == null) {
      return false;
    }
    return hasClassifierAttributes(this.logisticClassification_id);
  }

  private boolean hasClassifierAttributes(Long classifierId) {
    if (classifierId == null) return false;

    IClassifierService service = Storm.getBean(IClassifierService.class);
    return service.hasAttributes(classifierId);
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    Set<String> overrideColsSet = new HashSet<>(Arrays.asList("logisticOrderType_id", "shipper_id", "receiver_id", "name", "created_at", "status_id", "logisticClassification_id"));
    if (mef.field_name.equals("name")) {
      mef.columnNameRU = "Наименование маршрута";
      mef.use_on_edit = true;
    }

    if (!overrideColsSet.contains(mef.field_name)) {
      mef.use_on_table = false;
      mef.use_on_create = false;
    } else {
      mef.use_on_table = true;
      mef.show_on_table = true;

    }
  }

  @Override
  public Class<? extends EntityBase> getJPAEntityClass() {
    return RouteRevisionLogisticEntity.class;
  }

  @Override
  public String getMappedByField() {
    return "revision";
  }

  @Override
  public void overrideEntityConfig(StormEntityConfigMeta entityConfigMeta, UserBase usr, Search colSearch, StormWidgetParamsMeta.Contexts contextWp) {
    entityConfigMeta.setDisableCopy(true);
    super.overrideEntityConfig(entityConfigMeta, usr, colSearch, contextWp);
  }

  @Override
  public void initRecord(StormEntity model, Long copyFromId, UserBase usr, Locale locale) {
    super.initRecord(model, copyFromId, usr, locale);
    IDataSource ds = Storm.getBean(IDataSource.class);
    Long route_id = ds.executeInCommonTransaction((entityManager, local) -> entityManager.createQuery(
                    "select r.id from ItemEntity i join i.routes r where i.name = 'Эталонный маршрут'", Long.class)
            .getResultStream().findAny().orElse(null), null);
    Route route = Route.findByID(Route.class, route_id);

    RouteRevision revision = (RouteRevision) model;
    revision.route_id = route_id;
    revision.name = "Наименование " + Route.nextRevisionName(route);
  }

  @Override
  public void afterFillModelList(EntityManager em, List<? extends EntityBase> entities, List<?> models, StormWidgetParamsMeta.Contexts context) {
    if (models == null || models.isEmpty()) {
      return;
    }

    ClassifierEntity classifierEntity = em.createQuery("select cl from ClassifierEntity cl where cl.code = 'LOGISTIC_ROUTE'", ClassifierEntity.class).getSingleResult();

    for (EntityBase ent : entities) {
      RouteRevisionLogisticEntity entity = em.createQuery("select rrl from RouteRevisionLogisticEntity rrl where rrl.revision.id =: rrId", RouteRevisionLogisticEntity.class)
              .setParameter("rrId", ent.getId())
              .getSingleResult();
      if (entity.getLogisticClassification() == null) {
        entity.setLogisticClassification(classifierEntity);
        em.persist(entity);
      }
    }
  }
}
