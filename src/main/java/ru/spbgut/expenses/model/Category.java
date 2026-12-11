package ru.spbgut.expenses.model;

/**
 * Категории трат, их ровно 10.
 */
public enum Category {
    FOOD("Еда"),
    TRANSPORT("Транспорт"),
    HOUSING("Жильё"),
    HEALTH("Здоровье"),
    ENTERTAINMENT("Развлечения"),
    CLOTHES("Одежда"),
    COMMUNICATION("Связь"),
    EDUCATION("Образование"),
    GIFTS("Подарки"),
    OTHER("Прочее");

    private final String title;

    /**
     * @param title название категории по-русски
     */
    Category(String title) {
        this.title = title;
    }

    /**
     * Название категории по-русски.
     *
     * @return название категории
     */
    public String getTitle() {
        return title;
    }

    /**
     * Нужен, чтобы в выпадающем списке было русское название, а не FOOD.
     *
     * @return название категории
     */
    @Override
    public String toString() {
        return title;
    }
}
