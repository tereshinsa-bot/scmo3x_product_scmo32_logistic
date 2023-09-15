package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.logistic.domain.entity.lgstcs.DocumentTypeEntity;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;

@StormLang(ru = "Типы документов", en = "Document types")
public class DocumentType extends StormEntityJPA<DocumentTypeEntity> {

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

  @StormColumn(orderNum = 10, useOnLookup = true, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Наименование", en = "Name")
  @StormValidator(stdTypes = StormValidator.StdJS.scrvName, required = true, screenRequired = true)
  public String name;

  @StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true)
  @StormLang(ru = "Форматы", en = "Format")
  @StormFixedSelect(enumClass = Format.class)
  @StormJPA("format")
  public String format = Format.PDF.name();
}
