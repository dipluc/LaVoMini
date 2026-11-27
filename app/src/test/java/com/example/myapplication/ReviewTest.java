package com.example.myapplication;

import com.example.myapplication.core.database.Review;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReviewTest {

    @Test
    public void starsText_formatsClampedStars() {
        assertEquals("☆☆☆☆☆", Review.starsText(-1));
        assertEquals("★★★☆☆", Review.starsText(3));
        assertEquals("★★★★★", Review.starsText(5));
        assertEquals("★★★★★", Review.starsText(9));
    }

    @Test
    public void photoUriList_splitsPipeDelimitedPaths() {
        Review r = new Review();
        r.photoUris = "/data/user/0/app/files/a.jpg|/data/user/0/app/files/b.jpg| ";
        List<String> list = r.getPhotoUriList();
        assertEquals(2, list.size());
        assertEquals("/data/user/0/app/files/a.jpg", list.get(0));
        assertEquals("/data/user/0/app/files/b.jpg", list.get(1));
    }

    @Test
    public void hasShopReply_checksTrimmedContent() {
        Review r = new Review();
        assertFalse(r.hasShopReply());
        r.shopReply = "   ";
        assertFalse(r.hasShopReply());
        r.shopReply = "Cảm ơn bạn!";
        assertTrue(r.hasShopReply());
    }
}
