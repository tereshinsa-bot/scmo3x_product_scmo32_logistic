package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.NeedHazardousCargoDocumentsActionCfgEntity;
import ru.rightstep.scmo.models.base.ActionAbstract;
import ru.rightstep.scmo.models.scmo_mdm.Classifier;
import ru.rightstep.scmo.storm.annotation.StormColumn;
import ru.rightstep.scmo.storm.annotation.StormEntityRef;
import ru.rightstep.scmo.storm.annotation.StormLang;

/** Конфигурация действия "Проверка документов на хранение/выдачу" */
@StormLang(ru = "Конфигурация действия \"Проверка документов на хранение/выдачу\"", en = "\"Check storage documents\" action config")
public class CheckReceiptDocumentsActionCfg extends ActionAbstract<NeedHazardousCargoDocumentsActionCfgEntity> {

  @StormColumn(orderNum = 10, widgetType = StormColumn.widget.treeselect)
  @StormLang(ru = "Тип документа", en = "Document type")
  @StormEntityRef(lazyLinkTo = Classifier.class,
    backFilterJS = "bf().eq('!parent_code', '" + ClassifierEntity.Codes.DOC_TYPE + "').endBf")
  public Long classifier_id;
}
