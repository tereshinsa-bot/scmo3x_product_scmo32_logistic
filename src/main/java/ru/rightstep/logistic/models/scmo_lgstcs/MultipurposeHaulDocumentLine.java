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
import ru.rightstep.logistic.models.scmo_jm.MultipurposeHaulLog;
import ru.rightstep.scmo.interfaces.IWorkflowObjectLine;
import ru.rightstep.scmo.models.base.ITreeView;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.annotation.StormEntityConfig;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;

import javax.persistence.EntityManager;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

@StormLang(ru = "Консолидация в ДИ", en = "Multipurpose haul document line")
@StormEntityConfig(disableEdit = true, disableCopy = true)
public class MultipurposeHaulDocumentLine extends MultipurposeHaulLog implements IWorkflowObjectLine, ITreeView {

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
  public void validateBeforeSave(UserBase usr, StormWidgetParamsMeta.Contexts contextWp) {
    if (this.isJustCreated) {
      MultipurposeHaulDocument document = StormEntity.findByID(MultipurposeHaulDocument.class, this.document_id);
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
    MultipurposeHaulDocument parent = StormEntity.findByIDRO(MultipurposeHaulDocument.class, parentId);
    return (parent == null) ? null : parent.getWorkflowStep_id();
  }

	@Override
	public Search getSearchByMainObjectId(Long id) {
		return new Search().eqUnquoted("!document_id", id);
	}

  @Override
  public ITreeView findParent() {
    return StormEntity.findByID(MultipurposeHaulDocument.class, this.document_id);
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
