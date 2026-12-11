package util;

import java.util.List;
import java.util.stream.Collectors;
import model.Problem;

public class Page<T> {
    private List<T> items;
    private int pageNumber, totalItems, totalPages;

    public Page(List<T> items, int pageNumber, int totalItems, int totalPages) {
        this.items = items;
        this.pageNumber = pageNumber;
        this.totalItems = totalItems;
        this.totalPages = totalPages;
    }

    public List<T> getItems() { return items; }
    public int getPageNumber() { return pageNumber; }
    public int getTotalItems() { return totalItems; }
    public int getTotalPages() { return totalPages; }

    public static <T> Page<T> of(List<T> all, int page, int size) {
        int total = all.size();
        int pages = Math.max(1, (int) Math.ceil((double) total / size));
        int p = Math.max(1, Math.min(page, pages));
        List<T> slice = all.stream().skip((long) (p - 1) * size).limit(size).collect(Collectors.toList());
        return new Page<>(slice, p, total, pages);
    }

    public static <T extends Problem> List<T> ofType(List<Problem> list, Class<T> cls) {
        return list.stream().filter(cls::isInstance).map(cls::cast).collect(Collectors.toList());
    }

    public static double sumNumbers(List<? extends Number> nums) {
        return nums.stream().mapToDouble(Number::doubleValue).sum();
    }
}
