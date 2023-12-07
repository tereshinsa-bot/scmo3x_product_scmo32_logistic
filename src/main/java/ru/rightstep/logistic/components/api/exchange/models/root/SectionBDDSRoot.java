package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.SectionBDDSModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class SectionBDDSRoot extends AbstractRootModel<SectionBDDSModel> {
  public static final String NAME = "AnalyticalObject";

  @XmlElement(name="analyticalObject")
  private List<SectionBDDSModel> data;

  public List<SectionBDDSModel> getData() {
    return data;
  }

  public void setData(List<SectionBDDSModel> data) {
    this.data = data;
  }

}
