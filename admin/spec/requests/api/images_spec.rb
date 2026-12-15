require "rails_helper"

RSpec.describe "GET /api/images", type: :request do
  before { create_list(:image, 3) }

  it "returns 200" do
    get "/api/images"
    expect(response).to have_http_status(:ok)
  end

  it "returns JSON" do
    get "/api/images"
    expect(response.content_type).to include("application/json")
  end

  it "returns all images" do
    get "/api/images"
    expect(JSON.parse(response.body).length).to eq(3)
  end

  it "includes expected fields" do
    get "/api/images"
    item = JSON.parse(response.body).first
    expect(item.keys).to include("id", "title", "medium", "dimensions", "year", "position", "url")
  end

  it "returns saved dimensions alongside the other caption details" do
    image = create(:image, dimensions: "30 x 40 cm")
    get "/api/images"

    item = response.parsed_body.find { |entry| entry["id"] == image.id }
    expect(item).to include(
      "title" => image.title, "year" => image.year,
      "medium" => image.medium, "dimensions" => "30 x 40 cm"
    )
  end

  it "returns null when dimensions are missing" do
    get "/api/images"
    expect(response.parsed_body.first).to include("dimensions" => nil)
  end

  it "returns images ordered by position" do
    get "/api/images"
    positions = JSON.parse(response.body).map { |i| i["position"] }
    expect(positions).to eq(positions.sort)
  end

  it "excludes images where visible is false" do
    create(:image, visible: false)
    get "/api/images"
    expect(JSON.parse(response.body).length).to eq(3)
  end

  it "returns display_url as the url field" do
    get "/api/images"
    item = JSON.parse(response.body).first
    expect(item["url"]).to be_a(String).and include("cloudinary")
  end
end
