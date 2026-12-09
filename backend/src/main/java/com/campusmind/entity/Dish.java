package com.campusmind.entity;

import java.math.BigDecimal;

public class Dish {

    private Integer id;
    private Integer windowId;
    private String name;
    private BigDecimal price;
    private String emoji;
    private String tags;
    private Integer spicy;
    private BigDecimal rating;
    private Integer likes;
    private Integer sales;
    private String description;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getWindowId() { return windowId; }
    public void setWindowId(Integer windowId) { this.windowId = windowId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getEmoji() { return emoji; }
    public void setEmoji(String emoji) { this.emoji = emoji; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public Integer getSpicy() { return spicy; }
    public void setSpicy(Integer spicy) { this.spicy = spicy; }
    public BigDecimal getRating() { return rating; }
    public void setRating(BigDecimal rating) { this.rating = rating; }
    public Integer getLikes() { return likes; }
    public void setLikes(Integer likes) { this.likes = likes; }
    public Integer getSales() { return sales; }
    public void setSales(Integer sales) { this.sales = sales; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
