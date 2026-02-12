package net.k2.dao;

import net.k2.dao.model.BlockGeneric;

public interface BlockGenericDao {

    BlockGeneric selectBlockGeneric(String str, int type);

}
