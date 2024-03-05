package ru.rightstep.logistic.models.scmo_lgstcs;

import java.util.Locale;

import javax.persistence.EntityManager;

import org.springframework.context.ApplicationContext;

import ru.rightstep.logistic.domain.entity.lgstcs.DangerClassesEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_sys.LastFieldKey;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.annotation.StormValidator;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;

@StormLang(ru = "Классы опасности", en = "Danger classes")
public class DangerClasses extends StormEntityJPADict<DangerClassesEntity> {

  public static final String DANGER_CLASSES_BACK_FILTER_JS = "bf().eqUnq('!obsoleted', false).endBf";

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true, useInSingleString = true, useOnLookup = true)
  @StormLang(ru = "Класс опасности", en = "Hazard class")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvCode, required = true, screenRequired = true)
  public String hazardClass;

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true, useInSingleString = true, useOnLookup = true)
  @StormLang(ru = "UN номер", en = "UN number")
  @StormValidator(js = "function(x,o,oo) {return scrvDoValidate(x, o, oo, \"unNumber\", \"^UN_[0-9]{4}\", false, scrvNone, null, null, null, null, null, null, null, null, null);}", required = true, screenRequired = true)
  public String unNumber;

  @StormColumn(orderNum = 40, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Описание", en = "Description")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvDescription)
  public String description;

  @StormColumn(orderNum = 50)
  @StormLang(ru = "Устаревшая", en = "Obsoleted")
  public Boolean obsoleted = false;

  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);

    switch (mef.field_name) {
      case "str_code":
        mef.use_on_lookup = true;
        mef.is_screen_required = false;
        break;
      case "name":
        mef.use_on_lookup = false;
        mef.use_on_table = false;
        mef.show_on_table = false;
        mef.show_on_detail = false;
        mef.use_on_create = false;
        mef.use_on_edit = false;
        mef.use_on_copy = false;
        break;
    }
  }

  @Override
  public void validateBeforeSave(DangerClassesEntity entity, Locale locale, Contexts context, EntityManager em,	ApplicationContext appContext, UserBase usr) throws Exception {
  	super.validateBeforeSave(entity, locale, context, em, appContext, usr);
    if (str_code == null) {
      str_code = LastFieldKey.createLastFieldKey(usr, DangerClasses.class, "str_code", "", null);
    }
  }

}
