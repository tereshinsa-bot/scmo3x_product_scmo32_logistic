package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.AnalyticalObjectModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class AnalyticalObjectRoot extends AbstractRootModel<AnalyticalObjectModel> {
  public static final String NAME = "AnalyticalObject";

  @XmlElement(name="analyticalObject")
  private List<AnalyticalObjectModel> data;

  public List<AnalyticalObjectModel> getData() {
    return data;
  }

  public void setData(List<AnalyticalObjectModel> data) {
    this.data = data;
  }

}
