from pydantic import BaseModel


class SentimentTrendPoint(BaseModel):
    date: str
    positive: int
    neutral: int
    negative: int


class DashboardSummary(BaseModel):
    total_calls: int
    average_sales_score: float
    sentiment_trend: list[SentimentTrendPoint]
    weekly_improvement: float  # percentage change in avg score vs. previous week
