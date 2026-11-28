package com.example.wms.dto;

import java.util.List;

public class MenuItem {
    private String title;
    private String path;
    private String icon;
    private boolean adminOnly;
    private List<MenuItem> children;

    public MenuItem() {
    }

    public MenuItem(String title, String path, String icon) {
        this.title = title;
        this.path = path;
        this.icon = icon;
    }

    /** 仅管理员可见的菜单项。 */
    public static MenuItem adminOnly(String title, String path, String icon) {
        MenuItem item = new MenuItem(title, path, icon);
        item.adminOnly = true;
        return item;
    }

    public MenuItem(String title, String icon, List<MenuItem> children) {
        this.title = title;
        this.icon = icon;
        this.children = children;
    }

    public boolean isAdminOnly() {
        return adminOnly;
    }

    public void setAdminOnly(boolean adminOnly) {
        this.adminOnly = adminOnly;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public List<MenuItem> getChildren() {
        return children;
    }

    public void setChildren(List<MenuItem> children) {
        this.children = children;
    }
}
