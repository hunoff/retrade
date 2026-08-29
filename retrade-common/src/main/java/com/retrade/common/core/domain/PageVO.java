package com.retrade.common.core.domain;

import java.io.Serializable;
import java.util.List;

/**
 * 统一分页视图（《P0 接口契约》§1.2：分页对象含 list/total/page/size）。
 *
 * @param <T> 列表元素类型
 */
public class PageVO<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<T> list;
    private long total;
    private int page;
    private int size;

    public PageVO() {
    }

    public PageVO(List<T> list, long total, int page, int size) {
        this.list = list;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public List<T> getList() {
        return list;
    }

    public void setList(List<T> list) {
        this.list = list;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }
}
