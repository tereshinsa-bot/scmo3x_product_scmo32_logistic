package ru.rightstep.logistic.models.scmo_mdm;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.domain.entity.mdm.ClassifierEntity;
import ru.rightstep.logistic.domain.entity.mdm.DangerousGoodsEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.DangerClasses;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.Classifier;
import ru.rightstep.scmo.models.scmo_mdm.Item;
import ru.rightstep.scmo.models.scmo_mdm.Vendor;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntityJPA;
import ru.rightstep.scmo.storm.columnsearch.Search;

import javax.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static ru.rightstep.logistic.models.scmo_lgstcs.DangerClasses.DANGER_CLASSES_BACK_FILTER_JS;

@StormLang(en = "Safety data sheets", ru = "Паспорта безопасности")
public class DangerousGoods extends StormEntityJPA<DangerousGoodsEntity> {

	@StormColumn(orderNum = 10, useOnLookup = true, useOnEdit = false, useInSingleString = true)
	@StormLang(ru = "Номер", en = "#")
	@StormValidator(stdTypes = StormValidator.StdJS.scrvCode, screenRequired = true)
	@StormTBD()
	@StormJPA("code")
	public String str_code;

	@StormColumn(orderNum = 20, useOnCreate = true, useOnCopy = true, widgetType = StormColumn.widget.treeselect)
	@StormEntityRef(
			lazyLinkTo = Classifier.class,
			backFilterJS = "bf().eq('!parent_code', '" + ClassifierEntity.Codes.DOC_TYPE + "').endBf"
	)
	@StormLang(ru = "Тип документа", en = "Document type")
	@StormValidator(screenRequired = true)
	public Long classifier_id;

	@StormColumn(orderNum = 30)
	@StormLang(ru = "Класс опасности", en = "Hazard class")
	@StormEntityRef(lazyLinkTo = DangerClasses.class, backFilterJS = DANGER_CLASSES_BACK_FILTER_JS)
	@StormJPA("hazardClass_id")
	@StormValidator(required = true, screenRequired = true)
	public Long hazard_class_id;

	@StormColumn(orderNum = 40)
	@StormLang(ru = "Наименование", en = "Description")
	@StormValidator(stdTypes = StormValidator.StdJS.scrvDescription)
	public String description;

	@StormColumn(orderNum = 50)
	@StormLang(ru = "Устаревшая", en = "Obsoleted")
	public Boolean obsoleted = false;

	@StormColumn(orderNum = 60,
			widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME)
	)
	@StormLang(ru = "Дата начала действия", en = "Start date")
	@StormValidator(screenRequired = true)
	public LocalDateTime dateStart;

	@StormColumn(orderNum = 70,
			widgetParms = @StormWidgetParams(dateDisplayMode = StormWidgetParams.DateDisplayMode.DATETIME)
	)
	@StormLang(ru = "Дата окончания действия", en = "End date")
	@StormValidator(screenRequired = true)
	public LocalDateTime dateEnd;

	@StormColumn(orderNum = 80, useOnCreate = true, useOnCopy = true, disableSort = true)
	@StormEntityRef(lazyLinkTo = Item.class, isMultiple = true)
	@StormValidator(screenRequired = true)
	@StormLang(ru = "ТМЦ", en = "Items")
	public String itemList_ids;

	@StormColumn(orderNum = 90, useOnCreate = true, useOnCopy = true, useInSingleString = true)
	@StormLang(ru = "Поставщик", en = "Vendor")
	@StormEntityRef(lazyLinkTo = Vendor.class)
	@StormValidator(screenRequired = true)
	public Long vendor_id;

	@StormColumn(orderNum = 100, useOnCreate = true, useOnCopy = true)
	@StormLang(ru = "Ответственный", en = "Responsible")
	@StormEntityRef(lazyLinkTo = Employee.class)
	public Long responsible_id;

	@StormColumn(orderNum = 110)
	@StormLang(ru = "Тара для авиаперевозки", en = "Container")
	public String container;

	@StormColumn(orderNum = 120)
	@StormLang(ru = "Комментарий", en = "Comment")
	public String comment;

	@Override
	protected void afterEntityLoad(EntityManager em, List<? extends DangerousGoodsEntity> entities, Search search) {
		super.afterEntityLoad(em, entities, search);
		List<Long> ids = entities.stream().map(EntityBase::getId).collect(Collectors.toList());
		if (ids.isEmpty()) {
			return;
		}
		em.createQuery("select distinct e from DangerousGoodsEntity e " +
				"left join fetch e.itemList " +
				"where e.id in (:ids)", DangerousGoodsEntity.class)
			.setParameter("ids", ids)
			.getResultList();
	}
}
