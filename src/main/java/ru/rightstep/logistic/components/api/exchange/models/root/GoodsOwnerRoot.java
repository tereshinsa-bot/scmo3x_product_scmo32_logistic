package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.GoodsOwnerModel;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class GoodsOwnerRoot extends AbstractRootModel<GoodsOwnerModel> {

  public static final String NAME = "GoodsOwner";

  @XmlElement(name="goods_owner")
  private List<GoodsOwnerModel> data;

  public List<GoodsOwnerModel> getData() {
    return data;
  }

  public void setData(List<GoodsOwnerModel> data) {
    this.data = data;
  }
}
