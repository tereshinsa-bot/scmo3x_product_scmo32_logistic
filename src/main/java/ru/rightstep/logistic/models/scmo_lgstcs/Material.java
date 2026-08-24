package ru.rightstep.logistic.models.scmo_lgstcs;

import org.springframework.context.ApplicationContext;
import ru.rightstep.logistic.domain.entity.lgstcs.MaterialEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormJPA;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import jakarta.persistence.EntityManager;
import java.util.Locale;
import java.util.Objects;

@StormLang(ru = "Материалы", en = "Materials")
public class Material extends StormEntityJPA<MaterialEntity> {

  @StormColumn(orderNum = 10, useOnEdit = false)
  @StormLang(ru = "Код", en = "Code")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvInteger, required = true)
  @StormJPA("codeMaterial")
  public Integer codeMaterial;

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true, useInSingleString = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;

  @StormColumn(orderNum = 70)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;

  @Override
  public void validateBeforeSave(MaterialEntity entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    super.validateBeforeSave(entity, locale, context, em, appContext, usr);

    Long count = em.createQuery("select count(m) from MaterialEntity m", Long.class)
            .getResultStream().findAny().orElse(null);
    Integer codeMaterial;

    if (Objects.equals(count, 0L)) {
      codeMaterial = 1;
    } else {
      Integer maxCode = em.createQuery("select max(m.codeMaterial) from MaterialEntity m", Integer.class)
              .getResultStream().findAny().orElse(null);
      codeMaterial = ++maxCode;
    }
    this.codeMaterial = codeMaterial;
  }
}
