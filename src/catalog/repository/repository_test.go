package repository

import (
	"context"
	"sort"
	"testing"

	"github.com/aws-containers/retail-store-sample-app/catalog/config"
	"github.com/aws-containers/retail-store-sample-app/catalog/model"
	"github.com/stretchr/testify/assert"
	"github.com/stretchr/testify/require"
)

func newTestRepo(t *testing.T) CatalogRepository {
	repo, err := NewRepository(config.DatabaseConfiguration{Type: "sqlite"})
	require.NoError(t, err)
	return repo
}

func TestPriceFilterAndSort(t *testing.T) {
	repo := newTestRepo(t)
	ctx := context.Background()
	f := model.ProductFilter{MinPrice: 100, MaxPrice: 1000}

	all, err := repo.GetProducts(nil, f, "price_desc", 1, 100, ctx)
	require.NoError(t, err)
	require.NotEmpty(t, all)

	count, err := repo.CountProducts(nil, f, ctx)
	require.NoError(t, err)
	assert.Equal(t, len(all), count)

	prices := []int{}
	for _, p := range all {
		assert.GreaterOrEqual(t, p.Price, 100)
		assert.LessOrEqual(t, p.Price, 1000)
		prices = append(prices, p.Price)
	}
	assert.True(t, sort.SliceIsSorted(prices, func(i, j int) bool { return prices[i] > prices[j] }))
}

func TestKeywordComposesWithTagAndPrice(t *testing.T) {
	repo := newTestRepo(t)
	ctx := context.Background()

	everything, err := repo.GetProducts(nil, model.ProductFilter{}, "", 1, 100, ctx)
	require.NoError(t, err)
	kw := everything[0].Name[:3]

	got, err := repo.GetProducts(nil, model.ProductFilter{Keyword: " " + kw + " "}, "", 1, 100, ctx)
	require.NoError(t, err)
	assert.NotEmpty(t, got)

	none, err := repo.GetProducts(nil, model.ProductFilter{Keyword: "zzz-no-such-thing"}, "", 1, 100, ctx)
	require.NoError(t, err)
	assert.Empty(t, none)

	// LIKE wildcards in user input are literal.
	wild, err := repo.GetProducts(nil, model.ProductFilter{Keyword: "%"}, "", 1, 100, ctx)
	require.NoError(t, err)
	assert.Empty(t, wild)

	tag := everything[0].Tags[0].Name
	tagged, err := repo.GetProducts([]string{tag}, model.ProductFilter{MinPrice: 1}, "price_asc", 1, 100, ctx)
	require.NoError(t, err)
	n, err := repo.CountProducts([]string{tag}, model.ProductFilter{MinPrice: 1}, ctx)
	require.NoError(t, err)
	assert.Equal(t, len(tagged), n)
}
