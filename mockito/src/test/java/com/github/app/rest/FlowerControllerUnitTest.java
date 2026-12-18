package com.github.app.rest;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import com.github.app.api.Flower;
import com.github.domain.service.FlowerService;

@RunWith(MockitoJUnitRunner.class)
public class FlowerControllerUnitTest {
    @Mock
    private FlowerService flowerService;
    @InjectMocks
    private FlowerController flowerController;

    @Test
    public void delegatesNameCheck() {
        when(flowerService.analize("Poppy")).thenReturn("flower");
        Assert.assertEquals("flower", flowerController.isAFlower("Poppy"));
        verify(flowerService).analize("Poppy");
    }

    @Test
    public void forwardsNameAndPetalCount() {
        when(flowerService.isABigFlower("Poppy", 12)).thenReturn(true);
        Assert.assertTrue(flowerController.isABigFlower(new Flower("Poppy", 12)));
        verify(flowerService).isABigFlower("Poppy", 12);
    }

    @Test
    public void returnsNegativeServiceResult() {
        when(flowerService.isABigFlower("Poppy", 10)).thenReturn(false);
        Assert.assertFalse(flowerController.isABigFlower(new Flower("Poppy", 10)));
        verify(flowerService).isABigFlower("Poppy", 10);
    }
}
