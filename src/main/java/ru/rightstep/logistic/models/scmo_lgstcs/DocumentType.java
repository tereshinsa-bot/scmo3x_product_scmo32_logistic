package ru.rightstep.logistic.models.scmo_lgstcs;

import java.util.Locale;

import javax.persistence.EntityManager;

import org.springframework.context.ApplicationContext;

import ru.rightstep.logistic.domain.entity.lgstcs.DocumentTypeEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_sys.LastFieldKey;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPADict;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta.Contexts;

@StormLang(ru = "Типы документов", en = "Document types")
public class DocumentType extends StormEntityJPADict<DocumentTypeEntity> {

  public enum Format {
    @StormLang(ru = "PDF")
    PDF,
    @StormLang(ru = "JPG")
    JPG,
    @StormLang(ru = "DOC")
    DOC,
    @StormLang(ru = "DOCX")
    DOCX,
    @StormLang(ru = "XLS")
    XLS,
    @StormLang(ru = "XLSX")
    XLSX;
  }

  @StormColumn(orderNum = 30, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Форматы", en = "Format")
  @StormFixedSelect(enumClass = Format.class)
  @StormJPA("format")
  public String format = Format.PDF.name();

  @StormColumn(orderNum = 40)
  @StormLang(ru = "ТН", en = "Invoice")
  public Boolean invoice = false;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);

    switch (mef.field_name) {
      case "str_code":
        mef.use_on_create = false;
        mef.use_on_edit = false;
        mef.use_on_copy = false;
        break;
    }

  }

  @Override
  public void validateBeforeSave(DocumentTypeEntity entity, Locale locale, Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    if (str_code == null) {
      str_code = LastFieldKey.createLastFieldKey(usr, DocumentType.class, "str_code", "", null);
    }

  	super.validateBeforeSave(entity, locale, context, em, appContext, usr);
  }

}
