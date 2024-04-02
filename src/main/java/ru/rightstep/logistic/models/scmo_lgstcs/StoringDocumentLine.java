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

import org.springframework.context.ApplicationContext;
import ru.rightstep.core.components.security.Security;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.domain.entity.jm.TransportationLogViewEntity;
import ru.rightstep.logistic.models.scmo_jm.StoringLog;
import ru.rightstep.scmo.domain.entity.mdm.ExchangeRatesEntity;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.service.ExchangeRatesService;
import ru.rightstep.scmo.models.scmo_sys.SystemParams;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import static ru.rightstep.scmo.storm.annotation.StormColumn.widget.textArea;

@StormLang(ru = "Консолидация в ДИ", en = "Storing document line")
@StormEntityConfig(disableEdit = true, disableCopy = true)
public class StoringDocumentLine extends StoringLog implements IWorkflowObjectLine, ITreeView {

  @StormColumn(orderNum = 80, useOnEdit = false, isPersisted = false)
  @StormLang(ru = "Стоимость груза в рублях по курсу на дату отгрузки", en = "Amount in basic currency")
  public BigDecimal amount_basic_currency;

  @StormColumn(orderNum = 90, useOnEdit = false)
  @StormLang(ru = "Хрупкий", en = "Fragile")
  @StormJPA("logisticsorder_fragile")
  public Boolean fragile;

  @StormColumn(orderNum = 100, useOnEdit = false)
  @StormLang(ru = "Подвержен бою", en = "Prone to Broke")
  @StormJPA("logisticsorder_proneToBroke")
  public Boolean prone_to_broke;

  @StormColumn(orderNum = 110, useOnEdit = false)
  @StormLang(ru = "Запрещено кантовать", en = "Do not tilt")
  @StormJPA("logisticsorder_doNotTilt")
  public Boolean do_not_tilt;

  @StormColumn(orderNum = 120, useOnEdit = false)
  @StormLang(ru = "Кол-во ярусов штабелирования", en = "Number of stacking tiers")
  @StormJPA("logisticsorder_numberStackingTiers")
  public Integer number_stacking_tiers;

  @StormColumn(orderNum = 130, useOnEdit = false)
  @StormLang(ru = "Минимальная температура, °C", en = "Minimum temperature, °C")
  @StormJPA("logisticsorder_temperatureMin")
  public BigDecimal temperature_min;

  @StormColumn(orderNum = 140, useOnEdit = false)
  @StormLang(ru = "Максимальная температура, °C", en = "Maximum temperature, °C")
  @StormJPA("logisticsorder_temperatureMax")
  public BigDecimal temperature_max;

  @StormColumn(orderNum = 150, useOnEdit = false, showOnTable = false, widgetType = textArea)
  @StormLang(ru = "Особые отметки", en = "Special notes")
  @StormJPA("logisticsorder_note")
  public String note;


  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    if (Search.isNotEmpty(colSearch)) {
      colSearch.deleteSearchElement("showInTransportationLog");
      colSearch.deleteSearchElement("bomLevel");
      colSearch.deleteSearchElement("isNew");
      colSearch.deleteSearchElement("serviceType_id");
    }
    return colSearch;
  }

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);
    switch (mef.field_name) {
      case "status_id":
        mef.order_num = 50;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        break;
      case "grossWeight":
        mef.order_num = 60;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        break;
      case "qtyPackages":
        mef.order_num = 70;
        mef.show_on_table = true;
        mef.show_on_detail = true;
        mef.use_on_edit = false;
        break;
    }
  }

  @Override
  protected void afterFillModelList(EntityManager em, List<? extends TransportationLogViewEntity> entities, List<? extends StormEntity> models, Search search) {
    super.afterFillModelList(em, entities, models, search);

    SystemParams systemParams = SystemParams.obtainRO();

    ExchangeRatesService exchRatesService = getExchangeRatesService();

    for (StormEntity model : models) {
      StoringDocumentLine m = (StoringDocumentLine) model;
      if (m.currency_id != null) {
        BigDecimal amountBasicCurrency = m.amount;
        if (!Objects.equals(m.currency_id, systemParams.currency_id)) {
          ExchangeRatesEntity exchangeRate = exchRatesService.getExchangeRateByDate(m.currency_id, m.dateStart);
          if (exchangeRate != null) {
            BigDecimal ratio = exchangeRate.getRatio() == null ? BigDecimal.ONE : BigDecimal.valueOf(exchangeRate.getRatio());
            BigDecimal exchangeRateValue = exchangeRate.getExchangeRate();
            if (exchangeRateValue != null) {
              int places = exchangeRate.getCurrencybase() != null && exchangeRate.getCurrencybase().getPlacesStore() != null
                ? exchangeRate.getCurrencybase().getPlacesStore()
                : 2;
              amountBasicCurrency = amountBasicCurrency.multiply(exchangeRateValue).divide(ratio, places, BigDecimal.ROUND_HALF_UP);
            }
          }
        }
        m.amount_basic_currency = amountBasicCurrency;
      }
    }
  }

  private static ExchangeRatesService getExchangeRatesService() {
    return Storm.getBean(ExchangeRatesService.class);
  }

  @Override
  public void validateBeforeSave(UserBase usr, StormWidgetParamsMeta.Contexts contextWp) {
    if (this.isJustCreated) {
      StoringDocument document = StormEntity.findByID(StoringDocument.class, this.document_id);
      if (document == null) {
        throw new ApplicationException(StormResult.dbError(StormResult.Action.SAVE, usr, true, this.presentAsSingleString()));
      }
    }
  }

  @Override
  protected Boolean insteadOfDelete(StormEntity model, EntityManager em, ApplicationContext appContext) {
    User usr = User.findByLogin(Storm.getBean(Security.class).getUser(null));
    this.document_id = null;
    this.datePromisedEnd = null;
    StormResult res = super.save(usr, false, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }
    return true; //!!! Означает не вызывать стандартную операцию удаления
  }

  @Override
  public Long getWorkflowStep_id(Search colSearch) {
    Long parentId = this.document_id;
    if (parentId == null && colSearch != null) {
      parentId = colSearch.getSearchElementLongValue("!document_id");
    }
    StoringDocument parent = StormEntity.findByIDRO(StoringDocument.class, parentId);
    return (parent == null) ? null : parent.getWorkflowStep_id();
  }

  @Override
  public Search getSearchByMainObjectId(Long id) {
    return new Search().eqUnquoted("!document_id", id);
  }

  @Override
  public ITreeView findParent() {
    return StormEntity.findByID(StoringDocument.class, this.document_id);
  }

  @Override
  public Stream<ITreeView> streamChildren() {
    return Stream.empty();
  }

  @Override
  public boolean getParentContext() {
    return false;
  }


  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Collections.emptyList(); // Глушим наследованные действия
  }
}
