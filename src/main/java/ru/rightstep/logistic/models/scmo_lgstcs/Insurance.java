package ru.rightstep.logistic.models.scmo_lgstcs;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.context.ApplicationContext;
import ru.rightstep.logistic.domain.entity.lgstcs.InsuranceEntity;
import ru.rightstep.scmo.components.services.IDataSource;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Locale;

import static java.lang.Boolean.TRUE;

@StormLang(ru = "Страхование", en = "Insurance")
public class Insurance extends StormEntityJPA<InsuranceEntity> {

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;

  @StormColumn(orderNum = 20, useOnLookup = true, useOnCreate = true)
  @StormLang(ru = "Описание", en = "Description")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName)
  public String description;

  @StormColumn(orderNum = 30)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;

  @StormColumn(orderNum = 70)
  @StormLang(ru = "По умолчанию", en = "Default value")
  @StormJPA("defaultValue")
  public Boolean default_value = false;


  @Override
  public void validateBeforeSave(InsuranceEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);
    if (TRUE.equals(this.default_value)) {
      List<InsuranceEntity> prevDefaultEntities = em
        .createQuery("select e from InsuranceEntity e where e.defaultValue = true and e.id != :id", InsuranceEntity.class)
        .setParameter("id", this.id)
        .getResultList();
      for (InsuranceEntity ent : prevDefaultEntities) {
        ent.setDefaultValue(false);
      }
    }
  }

  /**
   * Получение ID записи с установленным флагом "По умолчанию"
   *
   * @return ID записи с установленным флагом "По умолчанию"
   */
  @JsonIgnore
  public static Long getDefaultRecordId() {
    return Storm.getBean(IDataSource.class).executeInCommonTransaction((em, l) -> em
      .createQuery("select e.id from InsuranceEntity e where e.defaultValue = true", Long.class)
      .getResultStream().findAny().orElse(null), null);
  }

}
